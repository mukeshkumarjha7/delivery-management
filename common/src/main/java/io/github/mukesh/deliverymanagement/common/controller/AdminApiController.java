package io.github.mukesh.deliverymanagement.common.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public abstract class AdminApiController extends AuthenticatedApiController {

    @ModelAttribute
    public void validateAdmin(HttpServletRequest request) {
        assertAdmin(request);
    }
}
