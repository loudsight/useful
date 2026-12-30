package com.loudsight.utilities.web.proxy;

import com.loudsight.useful.helper.logging.LoggingHelper;
import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.useful.helper.JvmClassHelper;
import com.loudsight.useful.helper.ExceptionHelper;
import com.loudsight.utilities.json.JsonHelper;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class UrlProxyHandler implements InvocationHandler {
    private static final LoggingHelper logger = LoggingHelper.wrap(MethodHandles.lookup().lookupClass());

    private final RestClient client;
    private final ProxiedRequestFilter[] filters;
    private final Map<String, UrlProxyRoutes.UrlRoute> urlRouteMap;

    public UrlProxyHandler(RestClient client,
                           Map<String, UrlProxyRoutes.UrlRoute> urlRouteMap,
                           ProxiedRequestFilter... filters) {
        this.client = client;
        this.filters = Stream.of(filters).toList().toArray(new ProxiedRequestFilter[0]);
        this.urlRouteMap = urlRouteMap;
    }

    @Override
    // CompareObjectsWithEquals: proxy == args[0] is intentional reference-identity comparison -
    // this branch IS the implementation of Object.equals() for the proxy, so calling .equals()
    // here would recurse back into this same invoke() method.
    // ExceptionAsFlowControl: the catch below is a blanket log-and-rethrow-unchecked wrapper for
    // the whole method, not flow control targeting the switch's defensive "unsupported HTTP
    // method" branch specifically.
    @SuppressWarnings({"PMD.CompareObjectsWithEquals", "PMD.ExceptionAsFlowControl", "ReferenceEquality"})
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(value = "REC_CATCH_EXCEPTION",
            justification = "Deliberate blanket log-and-rethrow-unchecked boundary for the whole "
                    + "reflective dispatch: RestClient, IntrospectedTransform and JvmClassHelper all "
                    + "surface failures as unchecked exceptions, and catch (Exception) is the "
                    + "single place they are logged before being re-thrown via uncheckedThrow.")
    public @Nullable Object invoke(Object proxy, Method method, Object[] args) {
        if ("equals".equals(method.getName())) {
            return proxy == args[0];
        }

        try {
            ProxiedRequest request = new ProxiedRequest();

            for (ProxiedRequestFilter filter : filters) {
                filter.filter(request);
            }
            var urlRoute = Objects.requireNonNull(urlRouteMap.get(method.getName()),
                    () -> "No URL route for method " + method.getName());
            RestClient.RequestHeadersUriSpec<?> reqUriSpec = switch (urlRoute.httpMethod()) {
                case GET -> client.get();
                case POST -> client.post();
                case PUT -> client.put();
                case DELETE -> client.delete();
                default -> throw new IllegalStateException("Unsupported HTTP method");
            };

            var parameterAnnotations = method.getParameterAnnotations();
            var uriVariables = new ArrayList<>();
            var queryParams = new ArrayList<Consumer<UriBuilder>>();
            for (int i = 0; i < parameterAnnotations.length; i++) {
                for (var parameterAnnotation : parameterAnnotations[i]) {
                    if (parameterAnnotation.annotationType() == RequestParam.class) {
                        var name = ((RequestParam) parameterAnnotation).value();
                        var argument = args[i];
                        queryParams.add(builder -> builder.queryParam(name, argument));
                    } else if (parameterAnnotation.annotationType() == PathVariable.class) {
                        uriVariables.add(args[i]);
                    }
                }
            }

            var bodyUriSpec = reqUriSpec.uri(builder -> {
                builder.replacePath(builder.build().getPath() + urlRoute.pathPattern().pattern());
                queryParams.forEach(queryParam -> queryParam.accept(builder));
                return builder.build(uriVariables.toArray());
            });

            request.getHeaders().getAll().forEach(bodyUriSpec::header);
//                if (requestMapping.consumes().length > 0) {
//                    ((WebClient.RequestBodyUriSpec)bodyUriSpec).contentType(MediaType.parseMediaType(requestMapping.consumes()[0]));
//                }

//            if (requestMapping.produces().length > 0) {
//                bodyUriSpec.accept(MediaType.parseMediaType(requestMapping.produces()[0]));
//            }
            var argList = new ArrayList<>(Arrays.asList(args == null? new Object[0] : args));

            for (Annotation[] parameterAnnotation1 : parameterAnnotations) {
                var parameterAnnotationList = new ArrayList<>();

                for (var parameterAnnotation : parameterAnnotation1) {
                    parameterAnnotationList.add(parameterAnnotation.annotationType());

                    if (parameterAnnotationList.contains(PathVariable.class)) {
                        argList.removeFirst();
                        break;
                    }
                }
            }

            if (!argList.isEmpty() && bodyUriSpec instanceof RestClient.RequestBodyUriSpec bodySpec) {
                byte[] result = IntrospectedTransform.serialize(argList.get(0));
                bodySpec.body(result);
            }
            var response = bodyUriSpec
                    .retrieve()
                    .toEntity(byte[].class)
                    ;

            var responseContent = response.getBody();

            if (responseContent == null || (responseContent.length == 1 && responseContent[0] == 0)) {
                return proxy;
            }

            Class<?> targetClass = method.getReturnType();
            if (targetClass != String.class) {
                targetClass = JvmClassHelper.classForName(
                        ((ParameterizedType) method.getGenericReturnType()).getActualTypeArguments()[0].getTypeName()
                );
            }
            return inflate(responseContent, targetClass);
        } catch (Exception e) {
            logger.logError("Unexpected exception: ", e);
            ExceptionHelper.uncheckedThrow(e);
            return null;
        }
    }

    private Object inflate(byte[] result, Class<?> targetClass) {
        var str = new String(result, Charset.defaultCharset()).trim();
        if (str.startsWith("[")) {
            return JsonHelper.fromJson(str, targetClass, JsonHelper.TypeToken.of());
        } else if (str.startsWith("{")) {
            return JsonHelper.fromJson(str, targetClass);
        } else {
            return str;
        }
    }
}