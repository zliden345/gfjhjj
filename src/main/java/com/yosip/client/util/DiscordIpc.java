package com.yosip.client.util;

import com.google.gson.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Minimal Discord Rich Presence over the local IPC pipe. All I/O runs off the game thread. */
public final class DiscordIpc {
    private static final Logger LOG = LoggerFactory.getLogger("yosip");
    private final String appId;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "yosip-discord");
        t.setDaemon(true);
        return t;
    });
    private Pipe pipe;

    private interface Pipe extends Closeable {
        void write(ByteBuffer data) throws IOException;
        void read(ByteBuffer into) throws IOException;
    }

    public DiscordIpc(String appId) { this.appId = appId; }

    public void update(String details, String state, long startedSeconds) {
        worker.execute(() -> {
            try {
                if (pipe == null) {
                    pipe = open();
                    JsonObject hello = new JsonObject();
                    hello.addProperty("v", 1);
                    hello.addProperty("client_id", appId);
                    exchange(0, hello);
                }
                JsonObject timestamps = new JsonObject();
                timestamps.addProperty("start", startedSeconds);
                JsonObject activity = new JsonObject();
                activity.addProperty("details", "Yosip Client · " + details);
                activity.addProperty("state", state);
                activity.add("timestamps", timestamps);
                JsonObject args = new JsonObject();
                args.addProperty("pid", ProcessHandle.current().pid());
                args.add("activity", activity);
                JsonObject frame = new JsonObject();
                frame.addProperty("cmd", "SET_ACTIVITY");
                frame.add("args", args);
                frame.addProperty("nonce", UUID.randomUUID().toString());
                exchange(1, frame);
            } catch (IOException e) {
                LOG.debug("Discord is not available: {}", e.toString());
                drop();
            }
        });
    }

    public void close() {
        worker.execute(this::drop);
        worker.shutdown();
    }

    private void drop() {
        if (pipe == null) return;
        try {
            pipe.close();
        } catch (IOException ignored) {
            // The connection is being thrown away anyway.
        }
        pipe = null;
    }

    private void exchange(int opcode, JsonObject payload) throws IOException {
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer out = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(opcode).putInt(body.length).put(body).flip();
        pipe.write(out);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        pipe.read(header);
        int length = header.getInt(4);
        if (length < 0 || length > 1 << 16) throw new IOException("bad frame");
        pipe.read(ByteBuffer.allocate(length));
    }

    private static Pipe open() throws IOException {
        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        for (int i = 0; i < 10; i++) {
            if (windows) {
                try {
                    RandomAccessFile file = new RandomAccessFile("\\\\?\\pipe\\discord-ipc-" + i, "rw");
                    return new Pipe() {
                        public void write(ByteBuffer d) throws IOException { file.write(d.array(), 0, d.limit()); }
                        public void read(ByteBuffer b) throws IOException { file.readFully(b.array()); }
                        public void close() throws IOException { file.close(); }
                    };
                } catch (IOException ignored) {
                    continue;
                }
            }
            String dir = System.getenv("XDG_RUNTIME_DIR");
            if (dir == null) dir = System.getenv("TMPDIR");
            if (dir == null) dir = "/tmp";
            Path path = Path.of(dir, "discord-ipc-" + i);
            if (!Files.exists(path)) continue;
            SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
            channel.connect(UnixDomainSocketAddress.of(path));
            return new Pipe() {
                public void write(ByteBuffer d) throws IOException {
                    while (d.hasRemaining()) channel.write(d);
                }
                public void read(ByteBuffer b) throws IOException {
                    while (b.hasRemaining()) {
                        if (channel.read(b) < 0) throw new IOException("closed");
                    }
                }
                public void close() throws IOException { channel.close(); }
            };
        }
        throw new IOException("Discord pipe not found");
    }
}
