package dev.nischal.portfolio.project3.config;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Lets controllers take a {@link WorkspaceId} parameter, read and validated from the request header. */
@Component
public class WorkspaceIdResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return WorkspaceId.class.equals(parameter.getParameterType());
    }

    @Override
    public WorkspaceId resolveArgument(MethodParameter parameter, ModelAndViewContainer mav, NativeWebRequest request,
                                       WebDataBinderFactory binderFactory) {
        return new WorkspaceId(request.getHeader(WorkspaceId.HEADER));
    }
}
