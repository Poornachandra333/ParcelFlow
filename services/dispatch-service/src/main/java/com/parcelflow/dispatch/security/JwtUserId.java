package com.parcelflow.dispatch.security;

import java.math.BigDecimal;

import com.parcelflow.dispatch.exception.InvalidIdentityTokenException;
import org.springframework.security.oauth2.jwt.Jwt;

public final class JwtUserId {

    private JwtUserId() {
    }

    public static long from(Jwt jwt) {
        Object claim = jwt.getClaims().get("uid");
        if (!(claim instanceof Number number)) {
            throw new InvalidIdentityTokenException();
        }
        try {
            long userId = new BigDecimal(number.toString()).longValueExact();
            if (userId > 0) {
                return userId;
            }
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new InvalidIdentityTokenException();
        }
        throw new InvalidIdentityTokenException();
    }
}
