package com.raju.auth.utility;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.security.Key; 

@Component
public class UtilityToken {
	
	 // Secret key (must be at least 256 bits for HS256)
    private static final String SECRET_KEY = "Dkjshsldhsldjls;djsldjas;ojdalsjdoodsjfgdskuhufddfgtfgf";
    private static final Key key = Keys.hmacShaKeyFor(SECRET_KEY.getBytes());

    public static String generateToken(String username, Map<String, Object> data) {
        return Jwts.builder()
        		.setId(UUID.randomUUID().toString()) // ✅ jti claim (unique token ID)
                .setSubject(username)
                .addClaims(data) // ✅ use addClaims instead of setClaims (safer)
                .setIssuedAt(new Date())
                .setIssuer("SHOP_APPLICATION")
                .setAudience("SHOP_USER")
                .setExpiration(new Date(System.currentTimeMillis() + 3600000)) // 1 hour expiry
                .signWith(key, SignatureAlgorithm.HS256) // ✅ modern usage
                .compact();
    }
    
 // ✅ Validate JWT (check signature + expiry)
    public static boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token); // throws exception if invalid
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ✅ Extract claims (payload data)
    public static Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

}
