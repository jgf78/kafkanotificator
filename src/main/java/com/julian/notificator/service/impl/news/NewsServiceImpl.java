
package com.julian.notificator.service.impl.news;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;

import org.apache.commons.text.StringEscapeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.julian.notificator.service.NewsService;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class NewsServiceImpl implements NewsService {

    @Value("${rss.proxy-url}")
    private String rssNewsUrl;

    @Value("${rss.proxy-url4}")
    private String rssSportUrl;

    @Override
    public String getHeadlines()
            throws IllegalArgumentException, FeedException, IOException {

        log.info("📰 Descargando RSS noticias generales...");

        SyndFeed feed = loadFeedNoCache(rssNewsUrl);

        log.info("📰 RSS noticias descargado correctamente. Entradas recibidas: {}",
                feed.getEntries().size());

        if (!feed.getEntries().isEmpty()) {
            log.info("📰 Primer titular general: {}",
                    feed.getEntries().get(0).getTitle());
        }

        StringBuilder sb = new StringBuilder();

        // Cabecera principal
        sb.append("📰 *RESUMEN DE ACTUALIDAD*\n");
        sb.append("━━━━━━━━━━━━━━━━━━━━\n\n");

        // Noticias generales
        sb.append(formatHeadlines(
                "🇪🇸 Noticias generales",
                "🗞️",
                feed,
                10,
                false
        ));

        sb.append("\n\n");

        // Noticias deportivas
        sb.append(getSportHeadlines());

        // Pie del mensaje
        sb.append("\n\n━━━━━━━━━━━━━━━━━━━━\n");
        sb.append("🤖 _Noticias recopiladas automáticamente · Notificator_");

        return sb.toString();
    }

    private String getSportHeadlines()
            throws IllegalArgumentException, FeedException, IOException {

        log.info("⚽ Descargando RSS noticias deportivas...");

        SyndFeed feed = loadFeedNoCache(rssSportUrl);

        log.info("⚽ RSS deportes descargado correctamente. Entradas recibidas: {}",
                feed.getEntries().size());

        if (!feed.getEntries().isEmpty()) {
            log.info("⚽ Primer titular deportivo: {}",
                    feed.getEntries().get(0).getTitle());
        }

        return formatHeadlines(
                "⚽ Primera División",
                "⚽",
                feed,
                7,
                true
        );
    }

    /**
     * Genera un bloque uniforme de titulares RSS.
     *
     * @param sectionTitle título de la sección
     * @param emoji emoji identificativo
     * @param feed feed RSS
     * @param limit máximo de noticias
     * @param includeDescription indica si se muestran descripciones
     * @return bloque de noticias formateado
     */
    private String formatHeadlines(
            String sectionTitle,
            String emoji,
            SyndFeed feed,
            int limit,
            boolean includeDescription) {

        StringBuilder sb = new StringBuilder();

        sb.append("*")
          .append(sectionTitle)
          .append("*\n");

        sb.append("────────────────────\n\n");

        int count = 1;

        for (var entry : feed.getEntries().stream().limit(limit).toList()) {

            String title = StringEscapeUtils.unescapeHtml4(entry.getTitle());

            // Titular
            sb.append("*")
              .append(String.format("%02d", count++))
              .append(" ")
              .append(emoji)
              .append("* ")
              .append(title)
              .append("\n");

            // Descripción (solo para noticias deportivas)
            if (includeDescription && entry.getDescription() != null) {

                String description = entry.getDescription().getValue();

                description = StringEscapeUtils.unescapeHtml4(description);
                description = description.replaceAll("<[^>]*>", "");
                description = description.replace("&nbsp;", " ");
                description = description.replaceAll("\\s+", " ").trim();

                // Eliminar texto residual del RSS
                if (description.endsWith("Leer")) {
                    description = description.substring(
                            0,
                            description.length() - 5
                    ).trim();
                }

                description = truncate(description, 250);

                if (!description.isBlank()) {
                    sb.append("   📝 _")
                      .append(description)
                      .append("_\n");
                }
            }

            // Separación entre noticias
            sb.append("\n");
        }

        return sb.toString().trim();
    }

    /**
     * Descarga un RSS evitando el uso de caché.
     */
    private SyndFeed loadFeedNoCache(String baseUrl)
            throws IOException, FeedException {

        String urlWithTimestamp = baseUrl
                + (baseUrl.contains("?") ? "&" : "?")
                + "t=" + System.currentTimeMillis();

        log.info("🌐 URL solicitada: {}", urlWithTimestamp);

        URL url = new URL(urlWithTimestamp);

        URLConnection connection = url.openConnection();

        connection.setUseCaches(false);
        connection.setRequestProperty(
                "Cache-Control",
                "no-cache, no-store, must-revalidate"
        );
        connection.setRequestProperty("Pragma", "no-cache");
        connection.setRequestProperty("Expires", "0");
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");

        SyndFeedInput input = new SyndFeedInput();

        try (XmlReader reader = new XmlReader(connection.getInputStream())) {
            return input.build(reader);
        }
    }

    /**
     * Limita la longitud de un texto.
     */
    private String truncate(String text, int maxLength) {

        if (text == null) {
            return "";
        }

        return text.length() > maxLength
                ? text.substring(0, maxLength) + "..."
                : text;
    }
}
