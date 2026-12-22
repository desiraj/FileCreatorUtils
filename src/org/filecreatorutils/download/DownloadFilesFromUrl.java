package org.filecreatorutils.download;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

/**
 * Methods to download files from urls
 * 
 * @author Desirée Abán
 *
 */
public class DownloadFilesFromUrl {
	// TODO insert
	private static final String MAIN_DIRECTORY = "{insert url here}";
	private static final String MAIN_FOLDER = "{insert result folder here}";

	public static void main(String[] args) throws IOException {
		download(URI.create(MAIN_DIRECTORY), Path.of(MAIN_FOLDER));
	}

	static void download(URI root, Path folder) throws IOException {
		URI base = root.getPath().endsWith("/") ? root : URI.create(root + "/");
		searchDirectory(base, base, folder, new HashSet<>());
	}

	private static void searchDirectory(URI root, URI directory, Path folder, Set<URI> visited) throws IOException {
		if (!visited.add(directory)) {
			return;
		}
		Files.createDirectories(folder);
		for (Element link : Jsoup.connect(directory.toString()).get().select("a[href]")) {
			URI uri = directory.resolve(link.attr("href"));
			URI relative = root.relativize(uri);
			if (relative.isAbsolute() || uri.getRawQuery() != null || uri.getRawFragment() != null) {
				continue;
			}
			String path = relative.getPath();
			if (path.isEmpty() || path.contains("\\") || path.contains(":") || path.startsWith("/")
					|| path.contains("../") || path.endsWith("/..") || path.equals("..")) {
				continue;
			}
			Path target = folder.resolve(path);
			if (path.endsWith("/")) {
				searchDirectory(root, uri, folder, visited);
			} else if (target.getFileName().toString().contains(".") && Files.notExists(target)) {
				Files.createDirectories(target.toAbsolutePath().getParent());
				try (InputStream input = uri.toURL().openStream()) {
					Files.copy(input, target);
				}
			}
		}
	}
}
