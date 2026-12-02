package Amruaz.journalApp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import Amruaz.journalApp.Service.EmailService;

@Controller
@RequestMapping("/mail")
public class EmailController {

	@Autowired
	private EmailService emailService;
	
	@PostMapping("/send")
	public ResponseEntity<String> sendMail(@RequestParam  String to , @RequestParam String subject , @RequestParam String text )
	{
		emailService.sendEmail(to, subject, text);
		return ResponseEntity.ok("Mail sent successfully");
	}
}
