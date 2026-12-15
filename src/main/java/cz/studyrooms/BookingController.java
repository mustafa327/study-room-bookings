package cz.studyrooms;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class BookingController {
    private final BookingService service;

    BookingController(BookingService service) {
        this.service = service;
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/")
    String schedule(@RequestParam(defaultValue = "false") boolean past, Model model) {
        model.addAttribute("past", past);
        model.addAttribute("bookings", service.list(past));
        model.addAttribute("rooms", service.rooms());
        return "schedule";
    }

    @GetMapping("/bookings/new")
    String newBooking(@RequestParam(required = false) Long room, Model model) {
        model.addAttribute("bookingForm", new BookingForm(room, "", 1, service.today(), null, null));
        return showForm(null, model);
    }

    @PostMapping("/bookings")
    String create(@Valid @ModelAttribute BookingForm bookingForm, BindingResult errors,
                  Model model, RedirectAttributes redirect) {
        return save(null, bookingForm, errors, model, redirect);
    }

    @GetMapping("/bookings/{id}/edit")
    String edit(@PathVariable long id, Model model) {
        model.addAttribute("bookingForm", BookingForm.from(service.find(id)));
        return showForm(id, model);
    }

    @PostMapping("/bookings/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute BookingForm bookingForm,
                  BindingResult errors, Model model, RedirectAttributes redirect) {
        return save(id, bookingForm, errors, model, redirect);
    }

    @GetMapping("/bookings/{id}/delete")
    String confirmDelete(@PathVariable long id, Model model) {
        model.addAttribute("booking", service.find(id));
        return "delete";
    }

    @PostMapping("/bookings/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes redirect) {
        service.delete(id);
        redirect.addFlashAttribute("notice", "Booking deleted.");
        return "redirect:/";
    }

    private String save(Long id, BookingForm form, BindingResult errors, Model model,
                        RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showForm(id, model);
        }
        try {
            if (id == null) {
                service.create(form);
                redirect.addFlashAttribute("notice", "Booking created.");
            } else {
                service.update(id, form);
                redirect.addFlashAttribute("notice", "Booking updated.");
            }
        } catch (BookingService.RuleViolation violation) {
            if (violation.field() == null) {
                errors.reject("booking.rule", violation.getMessage());
            } else {
                errors.rejectValue(violation.field(), "booking.rule", violation.getMessage());
            }
            return showForm(id, model);
        }
        return "redirect:/";
    }

    private String showForm(Long id, Model model) {
        model.addAttribute("bookingId", id);
        model.addAttribute("rooms", service.rooms());
        model.addAttribute("today", service.today());
        return "booking-form";
    }
}
