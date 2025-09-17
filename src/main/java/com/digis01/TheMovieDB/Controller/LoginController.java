package com.digis01.TheMovieDB.Controller;

import com.digis01.TheMovieDB.ML.Usuario;
import com.digis01.TheMovieDB.Service.LoginService;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;

@Controller
@RequestMapping("moviedb")
public class LoginController {

    @Autowired
    private LoginService autenticationService;

    private final String apiKey = "889c0d07f2b32505bd27aa3392cd7411";

    //Vista de peliculas
    @GetMapping
    public String Index(Model model, HttpSession session) {

        // Recuperamos el session_id desde la sesión
        String sessionId = (String) session.getAttribute("session_id");

        if (sessionId != null && !sessionId.isEmpty()) {

//            String apiKey = "889c0d07f2b32505bd27aa3392cd7411";
            RestTemplate restTemplate = new RestTemplate();

            model.addAttribute("Usuario", new Usuario());

            //Consumimos servicio de peliculas populares
            ResponseEntity<Map> responseEntity = restTemplate.getForEntity(
                    "https://api.themoviedb.org/3/movie/popular?api_key=" + apiKey,
                    Map.class
            );

            Map<String, Object> responseBody = responseEntity.getBody();

            //Listamos las peliculas
            List<Map<String, Object>> movies = (List<Map<String, Object>>) responseBody.get("results");

            //Consumimos servicio de peliculas favoritas del usuario
            ResponseEntity<Map> responseEntityFavorites = restTemplate.getForEntity(
                    "https://api.themoviedb.org/3/account/" + sessionId + "/favorite/movies?api_key=" + apiKey + "&session_id=" + sessionId,
                    Map.class
            );

            Set<Integer> favoriteIds = new HashSet<>();

            if (responseEntityFavorites.getStatusCode() == HttpStatus.OK) {
                List<Map<String, Object>> results = (List<Map<String, Object>>) responseEntityFavorites.getBody().get("results");
                
                //Ciclamos cada pelicula y marcamos el check donde encuentre coincidencias de id
                for (Map<String, Object> movie : results) {
                    Integer id = (Integer) movie.get("id");
                    favoriteIds.add(id);
                }
            }

            model.addAttribute("movies", movies);
            model.addAttribute("favoriteIds", favoriteIds);

            return "PeliculasIndex";

        } else {

            return "redirect:/moviedb/auth";

        }

    }

    //Vista del login
    @GetMapping("auth")
    public String Login(Model model, HttpSession session) {

//        String apiKey = "889c0d07f2b32505bd27aa3392cd7411";
        RestTemplate restTemplate = new RestTemplate();

        //Generar request token
        ResponseEntity<Map> tokenResponse = restTemplate.getForEntity(
                "https://api.themoviedb.org/3/authentication/token/new?api_key=" + apiKey,
                Map.class
        );

        if (tokenResponse.getStatusCode() != HttpStatus.OK) {
            return null;
        }

        String requestToken = (String) tokenResponse.getBody().get("request_token");
        model.addAttribute("requestToken", requestToken);

        model.addAttribute("Usuario", new Usuario());

        // Recuperamos el session_id desde la sesión
        String sessionId = (String) session.getAttribute("session_id");

        if (sessionId != null && !sessionId.isEmpty()) {
            return "redirect:/moviedb";
        } else {
            return "Login";
        }
    }

    //Proceso para generar sessionId
    @PostMapping("auth")
    public String procesarLogin(@ModelAttribute("Usuario") Usuario usuario, HttpSession session, @RequestParam("requestToken") String requestToken) {

        String sessionId = autenticationService.autenticacionConServicioExterno(usuario, requestToken);

        if (sessionId != null) {

            session.setAttribute("session_id", sessionId);

            return "redirect:/moviedb";

        } else {

            return "redirect:/moviedb/auth";

        }
    }

    //Log out
    @GetMapping("logout")
    public String logOut(Model model, HttpSession session) {
        RestTemplate restTemplate = new RestTemplate();

        // Recuperamos el session_id desde la sesión
        String sessionId = (String) session.getAttribute("session_id");

        // Construir el cuerpo
        Map<String, String> loginRequest = new HashMap<>();
        loginRequest.put("session_id", sessionId);

        // Crear headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Envolver el cuerpo y headers en un HttpEntity
        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(loginRequest, headers);

        ResponseEntity<Map> responseDelete = restTemplate.exchange(
                "https://api.themoviedb.org/3/authentication/session?api_key=" + apiKey,
                HttpMethod.DELETE,
                requestEntity,
                Map.class
        );

        if (responseDelete.getStatusCode() != HttpStatus.OK) {
            return null;
        }

        session.invalidate();

        return "redirect:/moviedb";
    }

    //Agregar a favoritos
    @PostMapping("/addFavorites")
    public ResponseEntity<String> agregarFavoritos(@RequestBody Map<String, Object> payload, HttpSession session) {

        // Recuperamos el session_id desde la sesión
        String sessionId = (String) session.getAttribute("session_id");

        Integer movieId = Integer.parseInt(payload.get("movieId").toString());
        Boolean favorite = Boolean.parseBoolean(payload.get("favorite").toString());

        Map<String, Object> movieRequest = new HashMap<>();

        movieRequest.put("media_type", "movie");
        movieRequest.put("media_id", movieId);
        movieRequest.put("favorite", favorite);

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(movieRequest, headers);

        String url = "https://api.themoviedb.org/3/account/" + sessionId + "/favorite?api_key=" + apiKey + "&session_id=" + sessionId;

        try {
            ResponseEntity<String> validateResponse = restTemplate.postForEntity(
                    url,
                    requestEntity,
                    String.class
            );

            return ResponseEntity.ok("Actualizado");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error al conectar con TMDb");
        }

    }
}
