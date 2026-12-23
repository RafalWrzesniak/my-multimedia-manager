package wrzesniak.rafal.my.multimedia.manager.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder;
import wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder.TokenUser;

import static wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder.TOKEN_HEADER;

@Component
@RequiredArgsConstructor
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    private final JwtTokenDecoder jwtTokenDecoder;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String token = webRequest.getHeader(TOKEN_HEADER);
        Class<?> type = parameter.getParameterType();
        if(type == String.class) {
            return jwtTokenDecoder.parseUsernameFromAuthorizationHeader(token);
        }
        if(type == TokenUser.class) {
            return jwtTokenDecoder.parseUserFromAuthorizationHeader(token);
        }
        throw new IllegalStateException("@CurrentUser does not support " + type);
    }
}
