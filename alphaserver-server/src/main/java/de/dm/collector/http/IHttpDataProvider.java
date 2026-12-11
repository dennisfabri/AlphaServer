package de.dm.collector.http;

import java.io.IOException;

public interface IHttpDataProvider {
    byte[] sendData(Request name) throws IOException;
}
