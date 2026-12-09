package com.mikeyphw.instaactions;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Exact source attestation. No version-only fallback and no APK modification. */
final class R1CCleanBuild {
    static final String VERSION = "459.0.0.0.54";
    static final long VERSION_CODE = 386505943L;
    static final long SIZE = 258786583L;
    static final String SHA256 = "373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846";
    private R1CCleanBuild() { }

    static boolean metadataMatches(String version, long code, long size) {
        return VERSION.equals(version) && VERSION_CODE == code && SIZE == size;
    }

    static boolean attest(File apk) throws IOException, NoSuchAlgorithmException {
        if (apk == null || !apk.isFile() || apk.length() != SIZE) return false;
        long modified = apk.lastModified();
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long total = 0;
        try (FileInputStream stream = new FileInputStream(apk)) {
            byte[] buffer = new byte[65536];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                total += count;
                if (total > SIZE) return false;
                digest.update(buffer, 0, count);
            }
        }
        StringBuilder hex = new StringBuilder(64);
        for (byte value : digest.digest()) {
            hex.append(Character.forDigit((value >>> 4) & 15, 16));
            hex.append(Character.forDigit(value & 15, 16));
        }
        return total == SIZE && apk.length() == SIZE && apk.lastModified() == modified
                && SHA256.contentEquals(hex);
    }
}
