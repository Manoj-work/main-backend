
package com.medhir.rest.controller.zitadel;

import com.medhir.rest.service.zitadel.ZitadelAuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/zitadel")
public class ZitadelTestController {

    @Autowired
    private ZitadelAuthService authService;

    @GetMapping("/token")
    public String getToken() {
        return authService.fetchAccessToken();
    }
}
