package org.filecreatorutils.bloggerclient;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * This class helps to migrate Blogger post to Wordpress post creating a sql
 * file for mysql database.
 * The only thing that you need to change is the commented "TODO" lines.
 * <p>
 * For further information, please consult the <a href=
 * "https://developers.google.com/blogger/docs/3.0/getting_started">Blogger
 * API<a>.
 * @author Desirée Abán
 *
 */
public class GenerateSQLInsertFile {

	// TODO replace appropriate blogger identifiers
	private static final String URL = "https://www.googleapis.com/blogger/v3/blogs/{BLOG_ID}/posts?key={OAUTH_ID}";
	private static final String REQUEST_SQL = "INSERT INTO wp_posts ( wp_posts.post_author, wp_posts.post_date, wp_posts.post_date_gmt, wp_posts.post_content, wp_posts.post_title, wp_posts.post_status, wp_posts.comment_status, wp_posts.ping_status, wp_posts.post_name, wp_posts.post_modified, wp_posts.post_modified_gmt, wp_posts.post_parent, wp_posts.guid, wp_posts.menu_order, wp_posts.post_type, wp_posts.comment_count, wp_posts.post_excerpt, wp_posts.to_ping, wp_posts.pinged, wp_posts.post_content_filtered) VALUES ";
	private static final String NEW_ELEMENT = "', '";

	public static void main(String[] args) throws IOException, InterruptedException {
		export(URL, Path.of("the-file-name.sql"));
	}

	static void export(String url, Path output) throws IOException, InterruptedException {
		try (HttpClient client = HttpClient.newHttpClient()) {
			final ObjectMapper mapper = new ObjectMapper();
			final StringBuilder line = new StringBuilder();
			String requestUrl = url;
			String pageToken;

			do {
				HttpRequest request = HttpRequest.newBuilder(URI.create(requestUrl))
						.header("Accept", "application/json").build();
				HttpResponse<String> response = client.send(request,
						HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
				if (response.statusCode() != 200) {
					throw new IOException("Blogger returned HTTP " + response.statusCode());
				}

				JsonNode posts = mapper.readTree(response.body());
				for (JsonNode post : posts.path("items")) {
					writeResponse(post, line);
				}

				pageToken = posts.path("nextPageToken").asText("");
				requestUrl = url + "&pageToken=" + URLEncoder.encode(pageToken, StandardCharsets.UTF_8);
			} while (!pageToken.isEmpty());
			Files.writeString(output, line);
		}
	}

	private static void writeResponse(final JsonNode post, StringBuilder line) {
		final String title = post.get("title").asText();
		final String published = changeFormatDate(post.get("published").asText());
		final String content = post.get("content").asText();
		final String updated = changeFormatDate(post.get("updated").asText());
		final String formattedTitle = Normalizer.normalize(title, Normalizer.Form.NFKD).replaceAll("\\W", "")
				.replaceAll("\\s", "-").toLowerCase();

		line.append(REQUEST_SQL);
		// post_author
		line.append("('1', '");
		// post_date
		line.append(published);
		line.append(NEW_ELEMENT);
		// post_date_gmt
		line.append(published);
		line.append(NEW_ELEMENT);
		// post_content
		line.append(content.replace("\n", "</br>").replace("\r", "</br>").replace("'", "''"));
		line.append(NEW_ELEMENT);
		// post_title
		line.append(title.replace("'", "''"));
		// post_status, comment_status, ping_status
		line.append("', 'publish', 'open', 'open', '");
		// post_name
		line.append(formattedTitle);
		line.append(NEW_ELEMENT);
		// post_modified
		line.append(updated);
		line.append(NEW_ELEMENT);
		// post_modified_gmt
		line.append(updated);
		// post_parent, guid
		//TODO please insert the Wordpress url
		line.append("', '0', 'https://{WORDPRESS_URL}/");
		line.append(formattedTitle);
		// menu_order, post_type, comment_count, post_excerpt, to_ping, pinged,
		// post_content_filtered
		line.append("', '0', 'post', '0', '', '', '', '');");
		line.append(String.format("%n"));
	}

	private static String changeFormatDate(String date) {
		return OffsetDateTime.parse(date).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate().toString();
	}
}
