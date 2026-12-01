package meteordevelopment.meteorclient.systems.modules.misc.swarm;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Executable integration tests; no game, account, or external network is required. */
public final class SwarmSecurityTest {
    private static final byte[] KEY = "test-only-key-01234567890123456789".getBytes(java.nio.charset.StandardCharsets.UTF_8);

    public static void main(String[] args) throws Exception {
        refusesMissingOrShortSecrets();
        refusesRemoteEndpoints();
        authenticatesAndPassesCommands();
        refusesWrongSecret();
        refusesLegacyProtocol();
        refusesReplayedProof();
        System.out.println("Swarm security: 6 integration checks passed.");
    }

    private static void refusesMissingOrShortSecrets() throws Exception {
        expectIOException(() -> SwarmSecurity.keyFrom(null));
        expectIOException(() -> SwarmSecurity.keyFrom("short"));
    }

    private static void refusesRemoteEndpoints() throws Exception {
        expectIOException(() -> SwarmSecurity.requireLocal("192.0.2.1"));
        expectIOException(() -> SwarmSecurity.requireLocal("0.0.0.0"));
        SwarmSecurity.requireLocal("localhost");
        SwarmSecurity.requireLocal("::1");
    }

    private static void authenticatesAndPassesCommands() throws Exception {
        try (ServerSocket listener = SwarmSecurity.listen(0); ExecutorService pool = Executors.newSingleThreadExecutor()) {
            check(listener.getInetAddress().isLoopbackAddress(), "Listener must bind loopback only");
            Future<String> received = pool.submit(() -> {
                try (Socket peer = listener.accept()) {
                    SwarmSecurity.authenticateHost(peer, KEY);
                    check(peer.getSoTimeout() == 0, "Handshake timeout must be cleared");
                    return new DataInputStream(peer.getInputStream()).readUTF();
                }
            });
            try (Socket worker = SwarmSecurity.connect("localhost", listener.getLocalPort(), KEY)) {
                new DataOutputStream(worker.getOutputStream()).writeUTF("swarm stop");
            }
            check("swarm stop".equals(received.get(8, TimeUnit.SECONDS)), "Command corrupted after handshake");
        }
    }

    private static void refusesWrongSecret() throws Exception {
        try (ServerSocket listener = SwarmSecurity.listen(0); ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<Boolean> refused = pool.submit(() -> {
                try (Socket peer = listener.accept()) {
                    SwarmSecurity.authenticateHost(peer, KEY);
                    return false;
                } catch (IOException expected) {
                    return true;
                }
            });
            expectIOException(() -> SwarmSecurity.connect("127.0.0.1", listener.getLocalPort(), new byte[32]));
            check(refused.get(8, TimeUnit.SECONDS), "Host accepted the wrong secret");
        }
    }

    private static void refusesLegacyProtocol() throws Exception {
        try (ServerSocket listener = SwarmSecurity.listen(0); ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<Boolean> refused = pool.submit(() -> {
                try (Socket peer = listener.accept()) {
                    SwarmSecurity.authenticateHost(peer, KEY);
                    return false;
                } catch (IOException expected) {
                    return true;
                }
            });
            try (Socket oldClient = new Socket("127.0.0.1", listener.getLocalPort())) {
                new DataOutputStream(oldClient.getOutputStream()).writeUTF("swarm exec /say should-not-run");
            }
            check(refused.get(8, TimeUnit.SECONDS), "Host accepted an unauthenticated old client");
        }
    }

    private static void refusesReplayedProof() throws Exception {
        byte[][] recorded = new byte[2][];
        try (ServerSocket listener = SwarmSecurity.listen(0); ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<?> recording = pool.submit(() -> {
                try (Socket peer = listener.accept()) {
                    SwarmSecurity.authenticateHost(peer, KEY);
                } catch (IOException expected) {
                    // Capture closes without sending a worker proof.
                }
                return null;
            });
            try (Socket raw = new Socket("127.0.0.1", listener.getLocalPort())) {
                DataOutputStream out = new DataOutputStream(raw.getOutputStream());
                DataInputStream in = new DataInputStream(raw.getInputStream());
                raw.setSoTimeout(8000);
                out.writeInt(0x4D535731);
                out.write(new byte[32]);
                out.flush();
                recorded[0] = in.readNBytes(32);
                recorded[1] = in.readNBytes(32);
            }
            recording.get(8, TimeUnit.SECONDS);
        }
        try (ServerSocket fakeHost = SwarmSecurity.listen(0); ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<?> replay = pool.submit(() -> {
                try (Socket peer = fakeHost.accept()) {
                    DataInputStream in = new DataInputStream(peer.getInputStream());
                    in.readInt();
                    in.readNBytes(32);
                    DataOutputStream out = new DataOutputStream(peer.getOutputStream());
                    out.write(recorded[0]);
                    out.write(recorded[1]);
                    out.flush();
                }
                return null;
            });
            expectIOException(() -> SwarmSecurity.connect("localhost", fakeHost.getLocalPort(), KEY));
            replay.get(8, TimeUnit.SECONDS);
        }
    }

    private static void expectIOException(IoOperation operation) throws Exception {
        try {
            operation.run();
            throw new AssertionError("Operation should have been refused");
        } catch (IOException expected) {}
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface IoOperation { void run() throws Exception; }
}
