package com.spider.mtgcard.util;

import java.io.*;
import java.net.*;
import java.util.Set;
import javax.imageio.ImageIO;

/** Fixed card-art sources only. Never fetch arbitrary URLs from players or imported files. */
public final class TrustedArtDownloads {
    public static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final Set<String> HOSTS = Set.of(
            "cards.scryfall.io", "images.pokemontcg.io", "cards.lorcast.io", "cmsassets.rgpub.io");

    public static URI validate(String url) throws IOException {
        try {
            URI uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || !HOSTS.contains(uri.getHost().toLowerCase(java.util.Locale.ROOT))
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                throw new IOException("Artwork URL is not an approved HTTPS card-image source");
            }
            return uri;
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IOException("Invalid artwork URL", e);
        }
    }

    public static byte[] readBounded(InputStream in, long declaredLength) throws IOException {
        if (declaredLength > MAX_BYTES) throw new IOException("Artwork exceeds 10 MB");
        byte[] bytes = in.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) throw new IOException("Artwork exceeds 10 MB");
        return bytes;
    }

    public static void validateImage(byte[] bytes) throws IOException {
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) throw new IOException("Artwork is not an image");
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Unsupported artwork image");
            var reader = readers.next();
            try {
                reader.setInput(input);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 8192 || h > 8192 || (long) w * h > 16_000_000L)
                    throw new IOException("Artwork dimensions exceed supported limits");
            } finally { reader.dispose(); }
        }
    }

    public static byte[] download(String url) throws IOException {
        URI uri = validate(url);
        for (int redirects = 0; redirects <= 3; redirects++) {
            var conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "mtgcard-art/1.0");
            conn.setRequestProperty("Accept", "image/png,image/jpeg,image/webp");
            try {
                int status = conn.getResponseCode();
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String location = conn.getHeaderField("Location");
                    if (location == null || redirects == 3) throw new IOException("Invalid artwork redirect");
                    uri = validate(uri.resolve(location).toString());
                    continue;
                }
                if (status != 200) throw new IOException("Artwork HTTP status " + status);
                String type = conn.getContentType();
                if (type == null || !type.toLowerCase(java.util.Locale.ROOT).startsWith("image/"))
                    throw new IOException("Artwork response is not an image");
                try (InputStream in = conn.getInputStream()) {
                    byte[] bytes = readBounded(in, conn.getContentLengthLong());
                    validateImage(bytes);
                    return bytes;
                }
            } finally { conn.disconnect(); }
        }
        throw new IOException("Too many artwork redirects");
    }

    private TrustedArtDownloads() {}
}
