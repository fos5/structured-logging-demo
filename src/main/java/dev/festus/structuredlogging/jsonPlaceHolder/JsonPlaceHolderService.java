package dev.festus.structuredlogging.jsonPlaceHolder;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class JsonPlaceHolderService {
    private final RestClient jsonPlaceHolderRestClient;

    public JsonPlaceHolderService(RestClient jsonPlaceHolderRestClient) {
        this.jsonPlaceHolderRestClient = jsonPlaceHolderRestClient;
    }

    public String getPlaceHolderData() {
        return jsonPlaceHolderRestClient.get()
                .uri("/posts")
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, ((request, response) -> {
                    throw new RuntimeException("Unexpected error occurred while retrieving json place holder data " + response.getStatusCode() + response.getHeaders());
                }))
                .onStatus(HttpStatusCode::is5xxServerError, ((request, response) -> {
                    throw new RuntimeException("Unexpected error occurred while retrieving json place holder data " + response.getStatusCode() + response.getHeaders());
                }))
                .body(String.class);
    }
    public String getPlaceHolderDataById(int id) {
        return jsonPlaceHolderRestClient.get()
                .uri("/posts/" + id)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, ((request, response) -> {
                    throw new RuntimeException("Unexpected error occurred while retrieving json place holder data " + response.getStatusCode() + response.getHeaders());
                }))
                .onStatus(HttpStatusCode::is5xxServerError, ((request, response) -> {
                    throw new RuntimeException("Unexpected error occurred while retrieving json place holder data " + response.getStatusCode() + response.getHeaders());
                }))
                .body(String.class);
    }

}
