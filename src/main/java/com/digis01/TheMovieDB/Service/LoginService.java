
package com.digis01.TheMovieDB.Service;

import com.digis01.TheMovieDB.ML.Usuario;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class LoginService {
    
    private final String apiKey = "889c0d07f2b32505bd27aa3392cd7411";
    private final RestTemplate restTemplate = new RestTemplate();
    
    public String autenticacionConServicioExterno(Usuario usuario, String requestToken) {
        
        try {

            Map<String, String> loginRequest = new HashMap<>();
            
            loginRequest.put("username", usuario.getUsername());
            loginRequest.put("password", usuario.getPassword());
            loginRequest.put("request_token", requestToken);
            
            //Validar el request token
            ResponseEntity<Map> validateResponse = restTemplate.postForEntity(
                    "https://api.themoviedb.org/3/authentication/token/validate_with_login?api_key=" + apiKey,
                    loginRequest,
                    Map.class
            );
            
            //Peticion no exitosa
            if (validateResponse.getStatusCode() != HttpStatusCode.valueOf(200)) {
                return null;
            }
            
            Map<String, String> sessionRequest = new HashMap<>();
            sessionRequest.put("request_token", requestToken);
            
            //Crear sesion
            ResponseEntity<Map> sessionResponse = restTemplate.postForEntity(
                    "https://api.themoviedb.org/3/authentication/session/new?api_key=" + apiKey,
                    sessionRequest,
                    Map.class
            );
            
            //Peticion no exitosa
            if (sessionResponse.getStatusCode() == HttpStatus.OK) {
                return (String) sessionResponse.getBody().get("session_id");
            }
            
        } catch (Exception ex) {
            ex.getLocalizedMessage();
        }
        
        return null;
    }
    
    
}
