package com.crm.chatwootcrm.adapter.in.rest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SellerPanelController {

    @GetMapping({"/seller-panel", "/seller-panel/"})
    public String sellerPanelIndex() {
        return "redirect:/seller-panel/index.html";
    }
}
