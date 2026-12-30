package com.loudsight.utilities.web.proxy;

import com.loudsight.useful.helper.logging.LoggingHelper;
import com.loudsight.introspection.IntrospectedHelper;
import com.loudsight.introspection.model.IntrospectedMethod;
import com.loudsight.introspection.MetaRepository;
import com.loudsight.useful.helper.ClassHelper;
import com.loudsight.useful.helper.ExceptionHelper;
import com.loudsight.utilities.json.JsonHelper;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;
import reactor.core.publisher.Mono;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

import static org.springframework.http.MediaType.ALL;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.web.servlet.function.RequestPredicates.GET;
import static org.springframework.web.servlet.function.RequestPredicates.POST;
import static org.springframework.web.servlet.function.RequestPredicates.PUT;
import static org.springframework.web.servlet.function.RouterFunctions.route;

public class UrlProxyRoutes <T, I extends T> {

    private static final LoggingHelper logger = LoggingHelper.wrap(MethodHandles.lookup().lookupClass());

    // Lower-case names of the only headers whose values are logged. Any other header may carry a
    // credential, including application-specific ones, so its value is redacted.
    private static final Set<String> LOGGABLE_HEADERS = Set.of(
            "accept", "accept-encoding", "accept-language", "cache-control", "connection",
            "content-length", "content-type", "host", "user-agent");

    /** A route that is only called through a proxy needs no entity method or media type; a served one needs both. */
    public record UrlRoute(HttpMethod httpMethod, Pattern pathPattern,
                           @Nullable IntrospectedMethod<?,?> entityMethod, @Nullable String mediaType) {

        Object handle(ServerRequest request, Object handlingInstance) {
            var result = Objects.requireNonNull(entityMethod, "entityMethod")
                    .invoke(ClassHelper.uncheckedCast(handlingInstance));

            if (result instanceof String resultStr && MediaType.TEXT_PLAIN_VALUE.equals(mediaType)) {
                return resultStr;
            }

            return JsonHelper.toJson(result);
        }
    }

    private final List<UrlRoute> urlRoutes;

    public UrlProxyRoutes(List<UrlRoute> routes) {
        this.urlRoutes = routes;
    }

    public RouterFunction<ServerResponse> getRoutes(String base, I instance) {
        return urlRoutes.stream()
                .map(urlRoute -> {
                    HttpMethod requestMethod = urlRoute.httpMethod();
                    var pathPattern = urlRoute.pathPattern();
                    var path = pathPattern.pattern();

                    if (!path.startsWith("/")) {
                        throw new IllegalArgumentException("UrlRoute path must start with '/'");
                    }

                    String fullPath = base.endsWith("/")
                            ? base.substring(0, base.length() - 1) + path
                            : base + path;

                    var requestPredicate = switch (requestMethod) {
                        case GET -> GET(fullPath);
                        case POST -> POST(fullPath);
                        case PUT -> PUT(fullPath);
                        default -> null;
                    };
                    if (requestPredicate == null) {
                        return null;
                    }

                    return route(requestPredicate, logAndExecute(request -> {
                        Object result = urlRoute.handle(request, instance);

                        return ServerResponse.ok()
                                .contentType(MediaType.parseMediaType(
                                        Objects.requireNonNull(urlRoute.mediaType(), "mediaType")))
                                .body(result)
//                                .onErrorResume(Exception.class, e -> ServerResponse.badRequest().build())
                                ;
                    }));
                })
                .filter(Objects::nonNull)
                .reduce(RouterFunction::and)
                .orElseThrow();
    }

    public Mono<Object[]> getParams(ServerRequest request, IntrospectedMethod<T, ?> method) {

        return Mono.just(
                method.parameters().stream().map(parameter -> {
                    var pathVariable = parameter.annotations()
                            .stream()
                            .filter(it -> it.getName().equals(PathVariable.class.getName()))
                            .findFirst();

                    if (pathVariable.isPresent()) {
                        var value = Objects.requireNonNull(
                                pathVariable.get().getProperties().get("value"), "@PathVariable value");
                        var pathVariableName = value.getValue().toString();
                        var pathVariableValue = request.pathVariable(pathVariableName);

                        return IntrospectedHelper.convert(pathVariableValue, parameter.parameterType());
                    }
//            return request.body(BodyExtractors.toDataBuffers())
//                    .map(DataBuffer::asByteBuffer)
//                    .map(it -> map(request.headers().contentType().orElse(MediaType.APPLICATION_OCTET_STREAM), it.array()))
//                    .singleOrEmpty();
//                .map(inflatingMapper);

                    return new Object();
                }).toArray()
        );
    }

    byte[] deflate(List<MediaType> accept, Object payload) {
        if (payload instanceof byte[] payloadBytes) {
            return payloadBytes;
        }
        if (payload instanceof Exception e) {
            ExceptionHelper.uncheckedThrow(e);
        }

        if (!accept.isEmpty()) {
            if (accept.stream().anyMatch(it -> it.equals(ALL)) ||
                    accept.stream().anyMatch(it -> it.equals(APPLICATION_JSON))) {
                if (payload instanceof Collection<?> collection) {
                    return JsonHelper.toJson(collection).getBytes(StandardCharsets.UTF_8);
                } else {
                    return JsonHelper.toJson(payload).getBytes(StandardCharsets.UTF_8);
                }
            }
            if (payload instanceof String str) {
                return str.getBytes(StandardCharsets.UTF_8);
            }
        }
        throw new IllegalStateException("fix it");
    }

    <R extends ServerResponse> HandlerFunction<R> logAndExecute(Function<ServerRequest, R> handler) {
        return (request) -> {
            logger.logInfo("Request: {} {}", request.method(), request.path());
            request.headers().asHttpHeaders()
                    .forEach(
                            (name, values) -> values.forEach(
                                    value -> logger.logInfo("{}={}", name, loggableValue(name, value)))
                    );

            return handler.apply(request);
        };
    }

    private static String loggableValue(String name, String value) {
        return LOGGABLE_HEADERS.contains(name.toLowerCase(Locale.ROOT)) ? value : "<redacted>";
    }

    public static class Builder<T, I extends T> {
        public List<UrlRoute> build() {
            return List.copyOf(routes);
        }

        @FunctionalInterface
        public interface A<T, I extends T, K> {
            Invocation<T, I, K> consumes(Function<T, K> methodCaller);
        }

        static class InterceptedInvocation {
            IntrospectedMethod<?, ?> method;

            InterceptedInvocation(IntrospectedMethod<?, ?> method) {
                this.method = method;
            }
        }

        public abstract static class Invocation<T, I extends T, K> {
            InterceptedInvocation interceptedInvocation;

            Invocation(InterceptedInvocation interceptedInvocation) {
                this.interceptedInvocation = interceptedInvocation;
            }

            public abstract Builder<T, I> produces(String mediaType);
        }

        List<UrlRoute> routes = new ArrayList<>();
        private final Class<T> aClass;
//        private final Map<Integer, List<Function<?, ?>>> paramExtractors = new HashMap<>();
//        private final AtomicInteger routeId = new AtomicInteger();

        // metaRepository is currently unused: kept on the constructor for the not-yet-wired
        // method-level topic resolution in path() (see the commented meta.getMethod call there).
        @SuppressWarnings("UnusedVariable")
        public Builder(Class<T> aClass, MetaRepository metaRepository) {
            this.aClass = aClass;
        }

        public String strFromPath() {
//            var x = paramExtractors.putIfAbsent(routeId.get(), new ArrayList<>());
            // x.add();
            return "";
        }

        public A<T, I, Object> path(HttpMethod httpMethod, String path) {
            final Queue<InterceptedInvocation> interceptedInvocations = new ArrayDeque<>();
            return new A<>() {
                final Object proxiedInstance = Proxy.newProxyInstance(Thread.currentThread().getContextClassLoader(),
                    new Class<?>[]{aClass},
                        (a, method, parameters) -> {
                    throw new UnsupportedOperationException("Fixme when meta supports methods");
                            // var entityMethod = meta.getMethod(method.getName());
                            // interceptedInvocations.add(new InterceptedInvocation(entityMethod, parameters));

//                            if ("equals".equals(method.getName())) {
//                                return this == parameters[0];
//                            }
//                            return null;
                        }
                );

                @Override
                // ReturnValueIgnored: the call is made purely so the dynamic proxy records the
                // intercepted invocation; the returned value is never a result we can use here.
                @SuppressWarnings("ReturnValueIgnored")
                public Invocation<T, I, Object> consumes(Function<T, Object> methodCaller) {
                    final T invocationInterceptor = ClassHelper.uncheckedCast(proxiedInstance);
                    methodCaller.apply(invocationInterceptor);
                    InterceptedInvocation interceptedInvocation = interceptedInvocations.poll();
                    return new Invocation<>(interceptedInvocation) {

                        @Override
                        public Builder<T, I> produces(String mediaType) {
                            UrlRoute urlRoute = new UrlRoute(
                                    httpMethod, compile(path), interceptedInvocation.method, mediaType);
                            routes.add(urlRoute);

                            return Builder.this;
                        }

                        private Pattern compile(String path) {
                            String newPath = path;
                            if (!newPath.startsWith("/")) {
                                newPath = "/" + newPath;
                            }
                            return Pattern.compile(newPath);
                        }
                    };
                }
            };
        }
    }
}
