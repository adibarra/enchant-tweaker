package com.adibarra.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.util.List;

/** crash-safe text file replacement used by ADConfig */
final class ADFiles {

    private ADFiles() {
    }

    /**
     * replaces a file's lines with one atomic rename, writing through symlinks to
     * the real file and keeping its posix owner, group and mode. on failure the old
     * file is untouched and no temporary file is left behind
     *
     * @param path
     *            the file to replace or create, which may be a symlink
     * @param lines
     *            the new lines, joined with newlines and no trailing newline
     * @throws IOException
     *             if the target is not a regular file, a link is broken or cyclic,
     *             or any step fails
     */
    static void replace(Path path, List<String> lines) throws IOException {
        Path absolute = path.toAbsolutePath();
        boolean existing = !Files.notExists(absolute, LinkOption.NOFOLLOW_LINKS);
        Path target = existing
            ? absolute.toRealPath()
            : absolute.getParent().toRealPath().resolve(absolute.getFileName());
        if (existing && !Files.isRegularFile(target))
            throw new IOException("Configuration target is not a regular file " + target);
        Path temporary = Files.createTempFile(target.getParent(), target.getFileName() + ".", ".tmp");
        try {
            Files.writeString(temporary, String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
            if (existing)
                copyPosixIdentity(target, temporary);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException suppressed) {
                e.addSuppressed(suppressed);
            }
            throw e;
        }
    }

    private static void copyPosixIdentity(Path original, Path replacement) throws IOException {
        PosixFileAttributeView originalView = Files.getFileAttributeView(original, PosixFileAttributeView.class);
        if (originalView == null)
            return;
        PosixFileAttributes expected = originalView.readAttributes();
        PosixFileAttributeView view = Files.getFileAttributeView(replacement, PosixFileAttributeView.class);
        PosixFileAttributes created = view.readAttributes();
        if (!expected.owner().equals(created.owner()))
            view.setOwner(expected.owner());
        if (!expected.group().equals(created.group()))
            view.setGroup(expected.group());
        boolean unix = original.getFileSystem().supportedFileAttributeViews().contains("unix");
        int mode = unix ? mode(original) : 0;
        if (unix)
            Files.setAttribute(replacement, "unix:mode", mode);
        else
            view.setPermissions(expected.permissions());
        PosixFileAttributes copied = view.readAttributes();
        if (!expected.owner().equals(copied.owner()) || !expected.group().equals(copied.group())
            || (unix ? mode(replacement) != mode : !expected.permissions().equals(copied.permissions())))
            throw new IOException("Could not keep the POSIX owner, group and mode of " + original);
    }

    private static int mode(Path path) throws IOException {
        return (Integer) Files.getAttribute(path, "unix:mode") & 07777;
    }
}
