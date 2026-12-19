package de.dm.collector;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.thoughtworks.xstream.XStream;

import de.dm.ares.data.Heat;
import de.dm.ares.data.TimeStorage;
import de.dm.ares.data.util.XStreamUtil;
import de.dm.collector.http.HttpServerThread;
import de.dm.collector.http.Request;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AlphaHttpServer {
    private static final Logger log = LoggerFactory.getLogger(AlphaHttpServer.class);

    private HttpServerThread server;
    private TimeStorage times;

    public AlphaHttpServer(TimeStorage t) {
        times = t;
        try {
            server = new HttpServerThread(1999, this::getData);
        } catch (IOException ioe) {
            log.error("Could not start HTTP server on port 1999", ioe);
            server = null;
        }
    }

    public boolean start() {
        if (server == null) {
            return false;
        }
        server.start();
        return true;
    }

    byte[] getData(Request name) {
        Heat[] heats = times.getHeats();
        return toData(heats);
    }

    public static byte[] toData(Heat[] heats) {
        XStream stream = XStreamUtil.getXStream();
        ByteArrayOutputStream fos = new ByteArrayOutputStream();
        stream.toXML(heats, fos);
        return fos.toByteArray();
    }

}
