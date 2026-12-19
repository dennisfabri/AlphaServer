package de.dm.collector.http;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.StringTokenizer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class HttpRequestThread extends Thread {
    private static final Logger log = LoggerFactory.getLogger(HttpRequestThread.class);

    private final byte[] empty = new byte[0];

    private Socket socket;
    private IHttpDataProvider source;

    // Konstruktor
    public HttpRequestThread(Socket s, IHttpDataProvider so) {
        setName("HttpRequestThread");
        socket = s;
        source = so;
    }

    // Verarbeiten der Requests
    @Override
    public void run() {
        try {
            PrintStream os = new PrintStream(socket.getOutputStream(), false, StandardCharsets.UTF_8);
            BufferedReader br = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            // erste Zeile lesen; z.B. "GET /hallo.html HTTP/1.0"
            String get = br.readLine();
            if (get == null) {
                socket.close();
                return;
            }
            StringTokenizer st = new StringTokenizer(get);
            String method = st.nextToken(); // Methode
            String filename = st.nextToken(); // Request-URI
            if (filename.endsWith("/")) {
                // evt. Indexfile anhaengen
                filename += "index.html";
            }

            String ct = guessContentType(filename); // Content-Type
            String version = "";
            if (st.hasMoreTokens()) {
                version = st.nextToken();
            }
            if ("POST".equals(method)) {
                String line = br.readLine();
                while ((line != null) && (line.trim().length() > 0)) {
                    line = br.readLine();
                }
                if (line != null) {
                    line = br.readLine();
                    if (line != null) {
                        line = line.trim();
                        if (line.length() > 0) {
                            filename += "?" + line;
                        }
                    }
                }
            }
            // restliche Sendung ignorieren
            socket.getInputStream().skip(socket.getInputStream().available());
            try {
                // die gefragte Datei lesen
                byte[] data = source.sendData(new Request(filename));
                if (data == null) {
                    data = empty;
                }

                // geg. Status-Zeile und Header senden
                if (version.startsWith("HTTP/1")) {
                    os.print("HTTP/1.0 200 OK\r\n");
                    os.print("Date: " + DateFormat.getInstance().format(new Date()) + "\r\n");
                    os.print("Server: BasicHttp/1.2\r\n");
                    os.print("Content-length: " + data.length + "\r\n");
                    os.print("Content-type: " + ct + "\r\n\r\n");
                }
                // geg. Datei senden
                if (!"HEAD".equals(method)) {
                    os.write(data);
                    // os.println(new String(data));
                }
                socket.close();
            } catch (Exception e) {
                log.error("HTTP request failed", e);
                // geg. File Not Found-Meldung senden
                // geg. Status-Zeile und Header senden
                if (version.startsWith("HTTP/1")) {
                    os.print("HTTP/1.0 404 File Not Found\r\n");
                    os.print("Date: " + DateFormat.getInstance().format(new Date()) + "\r\n");
                    os.print("Server: BasicHttp/1.2\r\n");
                    os.print("Content-type: text/html\r\n\r\n");
                }
                os.print("<HTML><HEAD><TITLE>File Not Found</TITLE></HEAD>"
                        + "<BODY><H1>HTTP Error 404: File Not Found</H1>" + "</BODY></HTML>");
                socket.close();
            }
        } catch (IOException e) {
            // Nothing to do
            log.error("Could not send HTTP error response", e);
        } catch (RuntimeException e) {
            // Nothing to do
            log.error("HTTP request failed", e);
        }
    }

    private static String guessContentType(String name) { // erraet den
        // MIME-Type
        // anhand der Extension
        String result = URLConnection.guessContentTypeFromName(name);
        if (result != null) {
            return result;
        }

        name = name.toLowerCase();
        if (name.endsWith(".html") || name.endsWith(".htm")) {
            return "text/html";
        } else if (name.endsWith(".txt") || name.endsWith(".java")) {
            return "text/plain";
        } else if (name.endsWith(".xml")) {
            return "text/xml";
        } else if (name.endsWith(".gif")) {
            return "image/gif";
        } else if (name.endsWith(".xls")) {
            return "application/octet-stream";
        } else if (name.endsWith(".class")) {
            return "application/octet-stream";
        } else if (name.endsWith(".pdf")) {
            return "application/pdf";
        } else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        } else {
            return "text/plain";
        }
    }
}
