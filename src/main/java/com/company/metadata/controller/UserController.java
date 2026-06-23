package com.company.metadata.controller;

import java.security.Principal;

import com.company.metadata.domain.UserAccountForm;
import com.company.metadata.service.UserAccountService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UserController {

    private final UserAccountService userAccountService;

    public UserController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userAccountService.findAllUsers());
        return "user/list";
    }

    @GetMapping("/users/new")
    public String newUser(Model model) {
        model.addAttribute("mode", "create");
        model.addAttribute("form", userAccountService.newForm());
        model.addAttribute("roles", userAccountService.findAllRoles());
        return "user/form";
    }

    @PostMapping("/users")
    public String createUser(@ModelAttribute("form") UserAccountForm form, Model model, RedirectAttributes redirectAttributes) {
        try {
            userAccountService.createUser(form);
            redirectAttributes.addFlashAttribute("notice", "User has been created.");
            return "redirect:/users";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("mode", "create");
            model.addAttribute("roles", userAccountService.findAllRoles());
            model.addAttribute("error", ex.getMessage());
            return "user/form";
        }
    }

    @GetMapping("/users/{userId}/edit")
    public String editUser(@PathVariable String userId, Model model) {
        model.addAttribute("mode", "edit");
        model.addAttribute("form", userAccountService.findForm(userId));
        model.addAttribute("roles", userAccountService.findAllRoles());
        return "user/form";
    }

    @PostMapping("/users/{userId}")
    public String updateUser(
            @PathVariable String userId,
            @ModelAttribute("form") UserAccountForm form,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        try {
            userAccountService.updateUser(userId, form);
            redirectAttributes.addFlashAttribute("notice", "User has been updated.");
            return "redirect:/users";
        } catch (IllegalArgumentException ex) {
            form.setUserId(userId);
            model.addAttribute("mode", "edit");
            model.addAttribute("roles", userAccountService.findAllRoles());
            model.addAttribute("error", ex.getMessage());
            return "user/form";
        }
    }

    @PostMapping("/users/{userId}/enable")
    public String enableUser(@PathVariable String userId, RedirectAttributes redirectAttributes) {
        userAccountService.updateEnabled(userId, true);
        redirectAttributes.addFlashAttribute("notice", "User has been enabled.");
        return "redirect:/users";
    }

    @PostMapping("/users/{userId}/disable")
    public String disableUser(@PathVariable String userId, Principal principal, RedirectAttributes redirectAttributes) {
        if (principal != null && principal.getName().equals(userId)) {
            redirectAttributes.addFlashAttribute("error", "You cannot disable your own account.");
            return "redirect:/users";
        }
        userAccountService.updateEnabled(userId, false);
        redirectAttributes.addFlashAttribute("notice", "User has been disabled.");
        return "redirect:/users";
    }
}
