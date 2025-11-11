package dev.festus.structuredlogging.config;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

public class BufferingClientHttpWrapper implements ClientHttpResponse {
    private final ClientHttpResponse response;
    private final byte[] responseBody;

    public BufferingClientHttpWrapper(ClientHttpResponse response, byte[] responseBody) {
        this.response = response;
        this.responseBody = responseBody;
    }


    @Override
    public HttpStatusCode getStatusCode() throws IOException {
        return response.getStatusCode();
    }

    @Override
    public String getStatusText() throws IOException {
        return response.getStatusText();
    }

    @Override
    public void close() {

    }


    @Override
    public InputStream getBody() throws IOException {
        return new ByteArrayInputStream(responseBody);
    }

    @Override
    public HttpHeaders getHeaders() {
        return response.getHeaders();
    }
}
