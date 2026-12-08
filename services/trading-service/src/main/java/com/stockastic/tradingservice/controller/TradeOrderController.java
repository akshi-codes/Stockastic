package com.stockastic.tradingservice.controller;

import com.stockastic.tradingservice.dto.request.PlaceOrderRequest;
import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;
import com.stockastic.tradingservice.dto.response.OrderResponse;
import com.stockastic.tradingservice.dto.response.OrderPreviewResponse;
import com.stockastic.tradingservice.service.OrderPreviewService;
import com.stockastic.tradingservice.service.TradeOrderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trading/orders")
public class TradeOrderController {
    private final TradeOrderService tradeOrderService;
    private final OrderPreviewService orderPreviewService;

     @Autowired
    public TradeOrderController(TradeOrderService tradeOrderService, OrderPreviewService orderPreviewService) {
        this.tradeOrderService = tradeOrderService;
        this.orderPreviewService = orderPreviewService;
    }

    public TradeOrderController(OrderPreviewService orderPreviewService) {
        this(null, orderPreviewService);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return tradeOrderService.placeOrder(request);
    }

    @PostMapping("/preview")
    @ResponseStatus(HttpStatus.OK)
    public OrderPreviewResponse preview(@Valid @RequestBody OrderPreviewRequest request) {
        return orderPreviewService.preview(request);
    }
}
