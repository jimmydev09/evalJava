package com.app.evaljava.controller;

import com.app.evaljava.dto.ExamStatusEvent;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class ExamWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;

    public ExamWebSocketController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }


    @MessageMapping("/exam-action")
    public void receiveClientMessage(String message) {

    }


    public void sendExamStatus(ExamStatusEvent event) {

        messagingTemplate.convertAndSend("/topic/exam-status", event);
    }
}