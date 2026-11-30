package za.co.hpsc.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(title = "hpsc-web", version = "19.0.0",
        description = "HPSC website backend."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "A JWT issued by the identity provider. Reads of /ipsc/** are public; everything that changes "
                + "data needs a token whose roles claim contains ADMIN.")
@SpringBootApplication
public class HpscWebApplication {

    static void main(String[] args) {
        SpringApplication.run(HpscWebApplication.class, args);
    }

}
