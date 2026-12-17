package com.moonligh.consult.framework;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * 摘要工具。哈希失败直接抛错，不返回空串。
 */
public final class Digests {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Digests() {
    }

    /**
     * 计算 SHA-256，返回 64 位小写十六进制。
     *
     * @param bytes 原始字节
     * @return 小写十六进制
     */
    public static String sha256Hex(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        return toHex(digest().digest(bytes));
    }

    /**
     * 计算 UTF-8 文本的 SHA-256。
     *
     * @param text 文本
     * @return 小写十六进制
     */
    public static String sha256Hex(String text) {
        Objects.requireNonNull(text, "text");
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 按顺序拼接多段 UTF-8 文本后计算 SHA-256。
     *
     * @param parts 文本段
     * @return 小写十六进制
     */
    public static String sha256Hex(String... parts) {
        Objects.requireNonNull(parts, "parts");
        MessageDigest digest = digest();
        for (String part : parts) {
            Objects.requireNonNull(part, "part");
            digest.update(part.getBytes(StandardCharsets.UTF_8));
        }
        return toHex(digest.digest());
    }

    /**
     * 多段文本用 0x00 分隔后计算 SHA-256；null 段按空串处理。
     * 用于执行载荷等需要区分相邻空段的场景。
     *
     * @param parts 文本段，可为 null
     * @return 小写十六进制
     */
    public static String sha256HexNullDelimited(String... parts) {
        MessageDigest digest = digest();
        if (parts != null) {
            for (String part : parts) {
                digest.update((part == null ? "" : part).getBytes(StandardCharsets.UTF_8));
                digest.update((byte) 0);
            }
        }
        return toHex(digest.digest());
    }

    /**
     * 读取输入流并计算 SHA-256。
     *
     * @param in 输入流
     * @return 小写十六进制
     */
    public static String sha256Hex(InputStream in) {
        Objects.requireNonNull(in, "in");
        try {
            MessageDigest digest = digest();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                if (read > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return toHex(digest.digest());
        } catch (IOException ex) {
            throw new IllegalStateException("读取输入流计算 SHA-256 失败", ex);
        }
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", ex);
        }
    }

    private static String toHex(byte[] raw) {
        char[] out = new char[raw.length * 2];
        for (int i = 0; i < raw.length; i++) {
            int value = raw[i] & 0xff;
            out[i * 2] = HEX[value >>> 4];
            out[i * 2 + 1] = HEX[value & 0x0f];
        }
        return new String(out);
    }
}
