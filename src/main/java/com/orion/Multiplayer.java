package com.orion;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Room-code multiplayer over a public MQTT broker (no own server needed).
 * The room code is the secret: whoever knows it can join the room.
 * Host is the authority for the initial world; after that every client
 * broadcasts its tile changes and player position.
 */
public final class Multiplayer {
    public static final class RemotePlayer {
        public String id;
        public String name = "Player";
        public float x;
        public float y;
        public float targetX;
        public float targetY;
        public int direction = 1;
        public int bodyFrame;
        public int handFrame;
        public int health = 100;
        public String genderPrefix = "female_";
        public int headIndex;
        public int hairIndex;
        public int hairColorIndex;
        public long lastSeenMs;
    }

    public interface Listener {
        void onStatus(String status);
        void onChat(String fromName, String text);
        void onPlayerJoined(String name);
        void onPlayerLeft(String name);
        void onWorldReceived();
    }

    private static final String[] BROKERS = {"broker.emqx.io", "test.mosquitto.org"};
    private static final int BROKER_PORT = 1883;
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int WORLD_CHUNK_CHARS = 12000;

    public final String clientId;
    public final String playerName;
    public final Map<String, RemotePlayer> remotePlayers = new LinkedHashMap<>();
    /** Local appearance sent with POS: gender|head|hair|hairColor. */
    public String appearance = "female_|0|0|0";
    public String roomCode;
    public boolean host;
    public boolean connected;
    public boolean worldReady;
    private long reliableSeq;
    private final java.util.ArrayDeque<Object[]> reliableQueue = new java.util.ArrayDeque<>();
    private final java.util.HashSet<String> seenReliable = new java.util.HashSet<>();
    public String status = "";

    private final Listener listener;
    private final ConcurrentLinkedQueue<String> inbox = new ConcurrentLinkedQueue<>();
    private Socket socket;
    private OutputStream out;
    private Thread readerThread;
    private volatile boolean running;
    private long lastPingMs;
    private long lastPosMs;
    private int[] tileSnapshot;
    private final Map<Integer, String> worldChunks = new LinkedHashMap<>();
    private int worldChunkTotal = -1;
    private String worldFromId;
    private String lastWorldEncoded;
    private int lastWorldTotal;
    private long lastChunkMs;
    private long lastJoinRetryMs;

    public Multiplayer(String playerName, Listener listener) {
        this.playerName = playerName;
        this.listener = listener;
        this.clientId = "p" + Long.toString(System.nanoTime(), 36)
            + Integer.toString((int) (Math.random() * 100000), 36);
    }

    public static String generateRoomCode() {
        StringBuilder sb = new StringBuilder();
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_CHARS.charAt(rnd.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    private String topic() {
        return "orion-remastered/v1/" + roomCode + "/msg";
    }

    /** Connect in a background thread; status arrives via listener/inbox processing. */
    public void connect(String code, boolean asHost) {
        disconnect(false);
        roomCode = code.trim().toUpperCase();
        host = asHost;
        worldReady = asHost;
        setStatus("Connecting...");
        running = true;
        readerThread = new Thread(this::connectLoop, "orion-multiplayer");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    /** Direct socket, or through the HTTP proxy from the environment when one is set
     *  (needed in sandboxed VMs where only proxied egress is allowed). */
    private Socket openSocket(String host, int port) throws IOException {
        String proxy = System.getenv("https_proxy");
        if (proxy == null) {
            proxy = System.getenv("HTTPS_PROXY");
        }
        if (proxy == null) {
            proxy = System.getenv("http_proxy");
        }
        boolean local = host.equals("localhost") || host.startsWith("127.")
            || host.startsWith("192.168.") || host.startsWith("10.");
        if (!local && proxy != null && !proxy.isBlank()) {
            try {
                return openViaProxy(proxy, host, port);
            } catch (Exception e) {
                System.out.println("ORION net proxy tunnel failed, trying direct: " + e.getMessage());
            }
        }
        return new Socket(host, port);
    }

    private Socket openViaProxy(String proxyUrl, String host, int port) throws IOException {
        java.net.URI uri = java.net.URI.create(proxyUrl);
        String proxyHost = uri.getHost();
        int proxyPort = uri.getPort() > 0 ? uri.getPort() : 3128;
        Socket tunnel = new Socket(proxyHost, proxyPort);
        tunnel.setSoTimeout(5000);
        OutputStream o = tunnel.getOutputStream();
        StringBuilder req = new StringBuilder();
        req.append("CONNECT ").append(host).append(':').append(port).append(" HTTP/1.1\r\n");
        req.append("Host: ").append(host).append(':').append(port).append("\r\n");
        if (uri.getUserInfo() != null) {
            String auth = Base64.getEncoder().encodeToString(
                uri.getUserInfo().getBytes(StandardCharsets.UTF_8));
            req.append("Proxy-Authorization: Basic ").append(auth).append("\r\n");
        }
        req.append("\r\n");
        o.write(req.toString().getBytes(StandardCharsets.UTF_8));
        o.flush();
        InputStream in = tunnel.getInputStream();
        StringBuilder resp = new StringBuilder();
        int c;
        while ((c = in.read()) >= 0) {
            resp.append((char) c);
            if (resp.toString().endsWith("\r\n\r\n")) {
                break;
            }
            if (resp.length() > 8192) {
                break;
            }
        }
        String statusLine = resp.toString().split("\r\n")[0];
        if (!statusLine.contains(" 200")) {
            tunnel.close();
            throw new IOException("proxy CONNECT refused: " + statusLine);
        }
        tunnel.setSoTimeout(0);
        return tunnel;
    }

    private void connectLoop() {
        Exception lastError = null;
        String override = System.getProperty("orion.broker");
        String[] brokers = override != null ? new String[]{override} : BROKERS;
        for (String broker : brokers) {
            if (!running) {
                return;
            }
            try {
                String brokerHost = broker;
                int brokerPort = BROKER_PORT;
                int colon = broker.lastIndexOf(':');
                if (colon > 0) {
                    brokerHost = broker.substring(0, colon);
                    brokerPort = Integer.parseInt(broker.substring(colon + 1));
                }
                socket = openSocket(brokerHost, brokerPort);
                socket.setTcpNoDelay(true);
                out = socket.getOutputStream();
                InputStream in = socket.getInputStream();
                mqttConnect(in);
                mqttSubscribe();
                connected = true;
                lastPingMs = System.currentTimeMillis();
                inbox.add("__STATUS__|Connected to room " + roomCode);
                System.out.println("ORION net connected broker=" + broker + " room=" + roomCode + " host=" + host);
                publish("HELLO|" + clientId + "|" + playerName + "|" + (host ? "1" : "0"));
                if (!host) {
                    publish("JOIN|" + clientId + "|" + playerName);
                }
                readLoop(in);
                return;
            } catch (Exception e) {
                lastError = e;
                System.out.println("ORION net broker failed " + broker + ": " + e.getMessage());
                closeSocket();
            }
        }
        connected = false;
        inbox.add("__STATUS__|Connection failed: " + (lastError == null ? "unknown" : lastError.getMessage()));
    }

    public void disconnect(boolean sendBye) {
        if (running && connected && sendBye) {
            try {
                publish("BYE|" + clientId + "|" + playerName);
            } catch (Exception ignored) {
            }
        }
        running = false;
        connected = false;
        closeSocket();
        remotePlayers.clear();
        tileSnapshot = null;
    }

    private void closeSocket() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        socket = null;
        out = null;
    }

    private void setStatus(String s) {
        status = s;
        if (listener != null) {
            listener.onStatus(s);
        }
    }

    // ---------- MQTT 3.1.1 minimal client (QoS 0) ----------

    private void mqttConnect(InputStream in) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        writeUtf(body, "MQTT");
        body.write(4); // protocol level 3.1.1
        body.write(0x02); // clean session
        body.write(0);
        body.write(60); // keepalive seconds
        writeUtf(body, "orion-" + clientId);
        writePacket(0x10, body.toByteArray());
        int[] header = readPacketHeader(in);
        if (header[0] != 0x20) {
            throw new IOException("unexpected CONNACK type " + header[0]);
        }
        byte[] payload = readFully(in, header[1]);
        if (payload.length < 2 || payload[1] != 0) {
            throw new IOException("broker refused connection");
        }
    }

    private void mqttSubscribe() throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(0);
        body.write(1); // packet id
        writeUtf(body, topic());
        body.write(0); // QoS 0
        writePacket(0x82, body.toByteArray());
    }

    private synchronized void publish(String message) {
        if (out == null) {
            return;
        }
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeUtf(body, topic());
            body.write(message.getBytes(StandardCharsets.UTF_8));
            writePacket(0x30, body.toByteArray());
        } catch (IOException e) {
            System.out.println("ORION net publish failed: " + e.getMessage());
        }
    }

    private void writePacket(int type, byte[] body) throws IOException {
        OutputStream o = out;
        if (o == null) {
            throw new IOException("not connected");
        }
        o.write(type);
        int len = body.length;
        do {
            int digit = len % 128;
            len /= 128;
            if (len > 0) {
                digit |= 0x80;
            }
            o.write(digit);
        } while (len > 0);
        o.write(body);
        o.flush();
    }

    private static void writeUtf(ByteArrayOutputStream body, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        body.write((bytes.length >> 8) & 0xFF);
        body.write(bytes.length & 0xFF);
        body.write(bytes);
    }

    private int[] readPacketHeader(InputStream in) throws IOException {
        int type = in.read();
        if (type < 0) {
            throw new IOException("connection closed");
        }
        int multiplier = 1;
        int length = 0;
        int digit;
        do {
            digit = in.read();
            if (digit < 0) {
                throw new IOException("connection closed");
            }
            length += (digit & 0x7F) * multiplier;
            multiplier *= 128;
        } while ((digit & 0x80) != 0);
        return new int[]{type, length};
    }

    private byte[] readFully(InputStream in, int length) throws IOException {
        byte[] data = new byte[length];
        int read = 0;
        while (read < length) {
            int n = in.read(data, read, length - read);
            if (n < 0) {
                throw new IOException("connection closed");
            }
            read += n;
        }
        return data;
    }

    private void readLoop(InputStream in) throws IOException {
        while (running) {
            int[] header = readPacketHeader(in);
            byte[] payload = readFully(in, header[1]);
            int type = header[0] & 0xF0;
            if (type == 0x30) { // PUBLISH
                int topicLen = ((payload[0] & 0xFF) << 8) | (payload[1] & 0xFF);
                int offset = 2 + topicLen;
                int qos = (header[0] >> 1) & 0x03;
                if (qos > 0) {
                    offset += 2;
                }
                String message = new String(payload, offset, payload.length - offset, StandardCharsets.UTF_8);
                inbox.add(message);
            }
        }
    }

    // ---------- Game protocol ----------

    /** Call every frame from the game thread. */
    public void update(World world, CharacterModel player, float dt) {
        String message;
        while ((message = inbox.poll()) != null) {
            handleMessage(world, message);
        }
        if (!connected) {
            return;
        }
        long now = System.currentTimeMillis();
        while (!reliableQueue.isEmpty() && (Long) reliableQueue.peek()[0] <= now) {
            publish((String) reliableQueue.poll()[1]);
        }
        if (now - lastPingMs > 30000) {
            lastPingMs = now;
            try {
                synchronized (this) {
                    writePacket(0xC0, new byte[0]); // PINGREQ
                }
            } catch (IOException ignored) {
            }
        }
        // Drop stale remote players.
        List<String> stale = new ArrayList<>();
        for (RemotePlayer rp : remotePlayers.values()) {
            if (now - rp.lastSeenMs > 20000) {
                stale.add(rp.id);
            }
            rp.x += (rp.targetX - rp.x) * Math.min(1f, dt * 12f);
            rp.y += (rp.targetY - rp.y) * Math.min(1f, dt * 12f);
        }
        for (String id : stale) {
            RemotePlayer rp = remotePlayers.remove(id);
            if (rp != null && listener != null) {
                listener.onPlayerLeft(rp.name);
            }
        }
        if (!host && !worldReady && now - lastJoinRetryMs >= 4000) {
            lastJoinRetryMs = now;
            if (worldChunkTotal > 0 && worldChunks.size() < worldChunkTotal
                    && now - lastChunkMs >= 3000) {
                StringBuilder missing = new StringBuilder();
                for (int i = 0; i < worldChunkTotal; i++) {
                    if (!worldChunks.containsKey(i)) {
                        if (missing.length() > 0) {
                            missing.append(',');
                        }
                        missing.append(i);
                    }
                }
                System.out.println("ORION net requesting missing world chunks: " + missing);
                publish("WANT|" + clientId + "|" + worldFromId + "|" + missing);
            } else if (worldChunkTotal <= 0) {
                publish("JOIN|" + clientId + "|" + playerName);
            }
        }
        if (worldReady && now - lastPosMs >= 100) {
            lastPosMs = now;
            publish("POS|" + clientId + "|" + playerName + "|"
                + Math.round(player.position.x) + "|" + Math.round(player.position.y) + "|"
                + player.direction + "|" + player.bodyFrame + "|" + player.handFrame + "|" + player.health + "|" + appearance);
            broadcastTileChanges(world);
        }
    }

    private void handleMessage(World world, String message) {
        if (message.startsWith("__STATUS__|")) {
            setStatus(message.substring("__STATUS__|".length()));
            return;
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length < 2 || parts[1].equals(clientId)) {
            return;
        }
        if ((parts[0].equals("TILE") || parts[0].equals("CHAT")) && parts.length >= 5) {
            String key = parts[1] + ":" + parts[parts.length - 1];
            if (!seenReliable.add(key)) {
                return;
            }
            if (seenReliable.size() > 5000) {
                seenReliable.clear();
            }
        }
        switch (parts[0]) {
            case "HELLO":
            case "HELLOACK":
            case "JOIN": {
                String id = parts[1];
                String name = parts.length > 2 ? parts[2] : "Player";
                boolean isNew = !remotePlayers.containsKey(id);
                RemotePlayer rp = remotePlayers.computeIfAbsent(id, k -> {
                    RemotePlayer r = new RemotePlayer();
                    r.id = k;
                    return r;
                });
                rp.name = name;
                rp.lastSeenMs = System.currentTimeMillis();
                if (isNew && listener != null) {
                    listener.onPlayerJoined(name);
                }
                if (host && parts[0].equals("JOIN")) {
                    sendWorld(world, id);
                }
                if (parts[0].equals("HELLO") && isNew) {
                    // Answer once so the newcomer sees us even before our next POS tick.
                    publish("HELLOACK|" + clientId + "|" + playerName + "|" + (host ? "1" : "0"));
                }
                break;
            }
            case "POS": {
                if (parts.length < 9) {
                    return;
                }
                String id = parts[1];
                RemotePlayer rp = remotePlayers.computeIfAbsent(id, k -> {
                    RemotePlayer r = new RemotePlayer();
                    r.id = k;
                    r.x = r.targetX = parseFloat(parts[3]);
                    r.y = r.targetY = parseFloat(parts[4]);
                    return r;
                });
                rp.name = parts[2];
                rp.targetX = parseFloat(parts[3]);
                rp.targetY = parseFloat(parts[4]);
                rp.direction = parseInt(parts[5], 1);
                rp.bodyFrame = parseInt(parts[6], 0);
                rp.handFrame = parseInt(parts[7], 0);
                rp.health = parseInt(parts[8], 100);
                if (parts.length >= 13) {
                    rp.genderPrefix = "male_".equals(parts[9]) ? "male_" : "female_";
                    rp.headIndex = Math.max(0, Math.min(4, parseInt(parts[10], 0)));
                    rp.hairIndex = Math.max(0, Math.min(4, parseInt(parts[11], 0)));
                    rp.hairColorIndex = Math.max(0, Math.min(4, parseInt(parts[12], 0)));
                }
                rp.lastSeenMs = System.currentTimeMillis();
                break;
            }
            case "TILE": {
                // TILE|sender|x,y,data,additionalData;x,y,...
                if (parts.length < 3 || !worldReady) {
                    return;
                }
                for (String entry : parts[2].split(";")) {
                    String[] f = entry.split(",");
                    if (f.length < 4) {
                        continue;
                    }
                    int x = parseInt(f[0], -1);
                    int y = parseInt(f[1], -1);
                    if (x < 0 || x >= world.tilesX || y < 0 || y >= world.tilesY) {
                        continue;
                    }
                    Tile tile = world.tiles[x + y * world.tilesX];
                    tile.data = parseInt(f[2], tile.data);
                    tile.additionalData = parseInt(f[3], tile.additionalData);
                    if (tileSnapshot != null) {
                        tileSnapshot[x + y * world.tilesX] = maskTile(tile.data);
                    }
                }
                world.blocksChanged = true;
                break;
            }
            case "WORLD": {
                // WORLD|sender|targetId|index|total|base64chunk
                if (host || parts.length < 6 || !parts[2].equals(clientId)) {
                    return;
                }
                int index = parseInt(parts[3], -1);
                int total = parseInt(parts[4], -1);
                if (index < 0 || total <= 0) {
                    return;
                }
                if (!parts[1].equals(worldFromId) || total != worldChunkTotal) {
                    worldChunks.clear();
                    worldFromId = parts[1];
                    worldChunkTotal = total;
                }
                worldChunks.put(index, parts[5]);
                lastChunkMs = System.currentTimeMillis();
                setStatus("Loading world " + worldChunks.size() + "/" + total + "...");
                if (worldChunks.size() >= total) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < total; i++) {
                        String chunk = worldChunks.get(i);
                        if (chunk == null) {
                            return;
                        }
                        sb.append(chunk);
                    }
                    worldChunks.clear();
                    worldChunkTotal = -1;
                    applyWorld(world, sb.toString());
                }
                break;
            }
            case "WANT": {
                // WANT|guestId|hostId|missingIndex,missingIndex,...
                if (!host || parts.length < 4 || !parts[2].equals(clientId)
                        || lastWorldEncoded == null) {
                    return;
                }
                System.out.println("ORION net resending world chunks " + parts[3] + " to " + parts[1]);
                for (String idx : parts[3].split(",")) {
                    int i = parseInt(idx, -1);
                    if (i < 0 || i >= lastWorldTotal) {
                        continue;
                    }
                    int from = i * WORLD_CHUNK_CHARS;
                    int to = Math.min(lastWorldEncoded.length(), from + WORLD_CHUNK_CHARS);
                    publish("WORLD|" + clientId + "|" + parts[1] + "|" + i + "|" + lastWorldTotal
                        + "|" + lastWorldEncoded.substring(from, to));
                }
                break;
            }
            case "CHAT": {
                if (parts.length >= 4 && listener != null) {
                    listener.onChat(parts[2], parts[3]);
                }
                break;
            }
            case "BYE": {
                RemotePlayer rp = remotePlayers.remove(parts[1]);
                if (rp != null && listener != null) {
                    listener.onPlayerLeft(rp.name);
                }
                break;
            }
            default:
                break;
        }
    }

    /** TILE/CHAT over QoS 0: send now and repeat twice; receivers dedupe by seq. */
    private void publishReliable(String message) {
        String withSeq = message + "|" + (++reliableSeq);
        publish(withSeq);
        long now = System.currentTimeMillis();
        reliableQueue.add(new Object[]{now + 300, withSeq});
        reliableQueue.add(new Object[]{now + 900, withSeq});
    }

    public void sendChat(String text) {
        String clean = text.replace('|', ' ').replace('\n', ' ').trim();
        if (!clean.isEmpty() && connected) {
            publishReliable("CHAT|" + clientId + "|" + playerName + "|" + clean);
        }
    }

    private void sendWorld(World world, String targetId) {
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream data = new DataOutputStream(raw);
            data.writeInt(world.spawnPlayerX);
            data.writeInt(world.spawnPlayerY);
            for (Tile tile : world.tiles) {
                data.writeInt(tile.data);
                data.writeInt(tile.additionalData);
            }
            data.flush();
            byte[] compressed = deflate(raw.toByteArray());
            String encoded = Base64.getEncoder().encodeToString(compressed);
            int total = (encoded.length() + WORLD_CHUNK_CHARS - 1) / WORLD_CHUNK_CHARS;
            lastWorldEncoded = encoded;
            lastWorldTotal = total;
            System.out.println("ORION net sending world to " + targetId + " chunks=" + total
                + " bytes=" + compressed.length);
            for (int i = 0; i < total; i++) {
                int from = i * WORLD_CHUNK_CHARS;
                int to = Math.min(encoded.length(), from + WORLD_CHUNK_CHARS);
                publish("WORLD|" + clientId + "|" + targetId + "|" + i + "|" + total + "|"
                    + encoded.substring(from, to));
            }
            takeTileSnapshot(world);
        } catch (IOException e) {
            System.out.println("ORION net sendWorld failed: " + e.getMessage());
        }
    }

    private void applyWorld(World world, String encoded) {
        try {
            byte[] compressed = Base64.getDecoder().decode(encoded);
            byte[] raw = inflate(compressed);
            DataInputStream data = new DataInputStream(new ByteArrayInputStream(raw));
            world.spawnPlayerX = data.readInt();
            world.spawnPlayerY = data.readInt();
            for (Tile tile : world.tiles) {
                tile.data = data.readInt();
                tile.additionalData = data.readInt();
            }
            world.itemEntities.clear();
            world.blocksChanged = true;
            worldReady = true;
            takeTileSnapshot(world);
            setStatus("World loaded, room " + roomCode);
            System.out.println("ORION net world applied spawnX=" + world.spawnPlayerX);
            if (listener != null) {
                listener.onWorldReceived();
            }
        } catch (Exception e) {
            setStatus("World load failed: " + e.getMessage());
            System.out.println("ORION net applyWorld failed: " + e.getMessage());
        }
    }

    private static int maskTile(int data) {
        // Ignore liquid bits: liquid simulation runs locally on every client.
        return data & ~(0x03 << 27);
    }

    private void takeTileSnapshot(World world) {
        tileSnapshot = new int[world.tiles.length];
        for (int i = 0; i < world.tiles.length; i++) {
            tileSnapshot[i] = maskTile(world.tiles[i].data);
        }
    }

    private void broadcastTileChanges(World world) {
        if (tileSnapshot == null) {
            takeTileSnapshot(world);
            return;
        }
        StringBuilder batch = new StringBuilder();
        int count = 0;
        for (int i = 0; i < world.tiles.length; i++) {
            int masked = maskTile(world.tiles[i].data);
            if (masked != tileSnapshot[i]) {
                tileSnapshot[i] = masked;
                int x = i % world.tilesX;
                int y = i / world.tilesX;
                if (count > 0) {
                    batch.append(';');
                }
                batch.append(x).append(',').append(y).append(',')
                    .append(world.tiles[i].data).append(',').append(world.tiles[i].additionalData);
                count++;
                if (count >= 200) {
                    publishReliable("TILE|" + clientId + "|" + batch);
                    batch.setLength(0);
                    count = 0;
                }
            }
        }
        if (count > 0) {
            publishReliable("TILE|" + clientId + "|" + batch);
        }
    }

    private static byte[] deflate(byte[] input) throws IOException {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        while (!deflater.finished()) {
            int n = deflater.deflate(buffer);
            out.write(buffer, 0, n);
        }
        deflater.end();
        return out.toByteArray();
    }

    private static byte[] inflate(byte[] input) throws IOException {
        try {
            Inflater inflater = new Inflater();
            inflater.setInput(input);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(buffer);
                if (n == 0 && inflater.needsInput()) {
                    break;
                }
                out.write(buffer, 0, n);
            }
            inflater.end();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IOException("inflate failed", e);
        }
    }

    private static float parseFloat(String s) {
        try {
            return Float.parseFloat(s);
        } catch (Exception e) {
            return 0f;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return fallback;
        }
    }
}
