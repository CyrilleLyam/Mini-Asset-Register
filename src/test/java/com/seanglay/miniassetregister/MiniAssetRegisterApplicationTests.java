package com.seanglay.miniassetregister;

import com.seanglay.miniassetregister.security.TestTokens;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        TestTokens.SECRET_PROPERTY,
        "bootstrap.admin.email=admin@example.com",
        "bootstrap.admin.password=correct horse battery"
})
class MiniAssetRegisterApplicationTests {

    @Test
    void contextLoads() {
    }

}
