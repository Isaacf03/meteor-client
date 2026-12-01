/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development. Privacy fork modifications, 2026.
 */
package meteordevelopment.meteorclient.systems.modules.misc.swarm;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Local-only, mutually authenticated Swarm. The old unauthenticated protocol is refused. */
public final class SwarmSecurity {
    private static final int MAGIC = 0x4D535731;
    private static final int SIZE = 32;
    private static final int TIMEOUT_MS = 5000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SwarmSecurity() {}

    public static byte[] sharedKey() throws IOException {
        return keyFrom(System.getenv("METEOR_SWARM_SECRET"));
    }

    static byte[] keyFrom(String secret) throws IOException {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < SIZE) {
            throw new IOException("Local Swarm requires METEOR_SWARM_SECRET (at least 32 random characters) in both instances.");
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }

    public static ServerSocket listen(int port) throws IOException {
        ServerSocket socket = new ServerSocket();
        try {
            socket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port));
            return socket;
        } catch (IOException | RuntimeException e) {
            socket.close();
            throw e;
        }
    }

    static void requireLocal(String host) throws IOException {
        InetAddress[] addresses = InetAddress.getAllByName(host);
        for (InetAddress address : addresses) {
            if (!address.isLoopbackAddress()) throw new IOException("Swarm is restricted to this computer.");
        }
    }

    public static Socket connect(String host, int port, byte[] key) throws IOException {
        requireLocal(host);
        Socket socket = new Socket();
        try {
            // Use a fixed loopback endpoint after validation, avoiding DNS re-resolution.
            socket.connect(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), TIMEOUT_MS);
            authenticateWorker(socket, key);
            return socket;
        } catch (IOException | RuntimeException e) {
            socket.close();
            throw e;
        }
    }

    public static void authenticateHost(Socket socket, byte[] key) throws IOException {
        if (!socket.getInetAddress().isLoopbackAddress()) throw new IOException("Non-local Swarm peer refused.");
        socket.setSoTimeout(TIMEOUT_MS);
        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        if (in.readInt() != MAGIC) throw new IOException("Unsupported Swarm protocol.");
        byte[] workerNonce = readFixed(in);
        byte[] hostNonce = nonce();
        out.write(hostNonce);
        out.write(proof(key, "host", workerNonce, hostNonce));
        out.flush();
        verify(readFixed(in), proof(key, "worker", workerNonce, hostNonce));
        socket.setSoTimeout(0);
    }

    static void authenticateWorker(Socket socket, byte[] key) throws IOException {
        if (!socket.getInetAddress().isLoopbackAddress()) throw new IOException("Non-local Swarm peer refused.");
        socket.setSoTimeout(TIMEOUT_MS);
        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        byte[] workerNonce = nonce();
        out.writeInt(MAGIC);
        out.write(workerNonce);
        out.flush();
        byte[] hostNonce = readFixed(in);
        verify(readFixed(in), proof(key, "host", workerNonce, hostNonce));
        out.write(proof(key, "worker", workerNonce, hostNonce));
        out.flush();
        socket.setSoTimeout(0);
    }

    private static byte[] nonce() {
        byte[] bytes = new byte[SIZE];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    private static byte[] readFixed(DataInputStream in) throws IOException {
        byte[] bytes = new byte[SIZE];
        in.readFully(bytes);
        return bytes;
    }

    private static byte[] proof(byte[] key, String role, byte[] worker, byte[] host) throws IOException {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(("meteor-local-swarm-v1:" + role).getBytes(StandardCharsets.UTF_8));
            mac.update(worker);
            return mac.doFinal(host);
        } catch (GeneralSecurityException e) {
            throw new IOException("Swarm authentication unavailable.", e);
        }
    }

    private static void verify(byte[] actual, byte[] expected) throws IOException {
        if (!MessageDigest.isEqual(actual, expected)) throw new IOException("Swarm authentication failed.");
    }
}
