package com.loudsight.utilities.web.proxy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class UrlProxyHandlerTest {

    interface Search {
        String search(@PathVariable("id") String id,
                      @RequestParam("first") String first,
                      @RequestParam("second") String second,
                      @RequestParam("third") String third);
    }

    @Test
    public void sendsEveryRequestParamWithItsOwnArgument() {
        var requested = new ArrayList<URI>();
        var client = RestClient.builder()
                .baseUrl("http://example.invalid")
                .requestInterceptor((request, body, execution) -> {
                    requested.add(request.getURI());
                    return okResponse();
                })
                .build();
        var route = new UrlProxyRoutes.UrlRoute(HttpMethod.GET, Pattern.compile("/items/{id}", Pattern.LITERAL), null, null);
        var proxy = new UrlProxyFactory(Map.of("search", route)).proxy(client, Search.class);

        assertEquals("ok", proxy.search("7", "a", "b", "c"));

        assertEquals(List.of(URI.create("http://example.invalid/items/7?first=a&second=b&third=c")), requested);
    }

    private static ClientHttpResponse okResponse() {
        return new ClientHttpResponse() {
            @Override
            public HttpStatusCode getStatusCode() {
                return HttpStatus.OK;
            }

            @Override
            public String getStatusText() {
                return "OK";
            }

            @Override
            public HttpHeaders getHeaders() {
                return new HttpHeaders();
            }

            @Override
            public InputStream getBody() {
                return new ByteArrayInputStream("ok".getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public void close() {
                // nothing to release
            }
        };
    }
}
