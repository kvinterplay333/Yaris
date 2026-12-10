package io.github.kvinterplay333.yaris;
import java.nio.file.*;
import java.io.*;
import java.util.*;
public final class LocalAssets {
    public static List<String> list(Path folder,Set<String> extensions) throws IOException {
        try(var stream=Files.list(folder)) {
            return stream.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)).map(p->p.getFileName().toString()).filter(n->extensions.stream().anyMatch(e->n.toLowerCase(Locale.ROOT).endsWith(e))).sorted().toList();
        }
    }
    public static Path resolve(Path folder,String name) throws IOException {
        Path p=folder.resolve(name).normalize();
        if(!folder.normalize().equals(p.getParent())||!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid asset");
        return p;
    }
}
