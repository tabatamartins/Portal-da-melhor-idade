package br.edu.ifsp.portalmelhoridade.controller;

import br.edu.ifsp.portalmelhoridade.service.CatalogoService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class PaginaController {

    private final CatalogoService catalogo;

    public PaginaController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("catalogo", catalogo.catalogo());
        return "index";
    }

    /** Endpoint leve de verificação de saúde e keep-alive (sem consultas ao banco). */
    @GetMapping("/health")
    @ResponseBody
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("ok");
    }
}
