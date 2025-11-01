package com.comp5348.delivery.client;

import com.comp5348.common.grpc.StoreServiceGrpc;
import com.comp5348.common.grpc.StoreServiceOuterClass;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class StoreGrpcClient {
    private static final Logger log = LoggerFactory.getLogger(StoreGrpcClient.class);
    
    @GrpcClient("storeservice")
    private StoreServiceGrpc.StoreServiceBlockingStub storeServiceStub;
    
    public record OrderInfo(Long userId, BigDecimal totalAmount, String email) {}
    
    /**
     * Get order status by order ID
     */
    public Optional<String> getOrderStatus(Long orderId) {
        try {
            log.info("Calling gRPC GetOrderStatus for orderId: {}", orderId);
            
            StoreServiceOuterClass.GetOrderStatusRequest request = 
                StoreServiceOuterClass.GetOrderStatusRequest.newBuilder()
                    .setOrderId(orderId)
                    .build();
            
            StoreServiceOuterClass.GetOrderStatusResponse response = 
                storeServiceStub.getOrderStatus(request);
            
            if (response.getFound()) {
                log.info("✅ Found status for order {}: {}", orderId, response.getStatus());
                return Optional.of(response.getStatus());
            } else {
                log.warn("No order found: {}", orderId);
                return Optional.empty();
            }
            
        } catch (Exception e) {
            log.error("Error getting order status via gRPC: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }
    
    /**
     * Check if order is paid
     */
    public boolean isPaid(Long orderId) {
        return getOrderStatus(orderId).map("PAID"::equals).orElse(false);
    }
    
    /**
     * Get order information (userId, totalAmount, email)
     */
    public Optional<OrderInfo> getOrderInfo(Long orderId) {
        try {
            log.info("Calling gRPC GetOrderInfo for orderId: {}", orderId);
            
            StoreServiceOuterClass.GetOrderInfoRequest request = 
                StoreServiceOuterClass.GetOrderInfoRequest.newBuilder()
                    .setOrderId(orderId)
                    .build();
            
            StoreServiceOuterClass.GetOrderInfoResponse response = 
                storeServiceStub.getOrderInfo(request);
            
            if (response.getFound()) {
                BigDecimal totalAmount = new BigDecimal(response.getTotalAmount());
                OrderInfo info = new OrderInfo(
                    response.getUserId(),
                    totalAmount,
                    response.getEmail()
                );
                log.info("✅ Found order info for order {}: userId={}, amount={}, email={}", 
                        orderId, info.userId(), info.totalAmount(), info.email());
                return Optional.of(info);
            } else {
                log.warn("No order info found for: {}", orderId);
                return Optional.empty();
            }
            
        } catch (Exception e) {
            log.error("Error getting order info via gRPC: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }
    
    /**
     * Update order status
     */
    public boolean updateOrderStatus(Long orderId, String status) {
        try {
            log.info("Calling gRPC UpdateOrderStatus for orderId: {}, status: {}", orderId, status);
            
            StoreServiceOuterClass.UpdateOrderStatusRequest request = 
                StoreServiceOuterClass.UpdateOrderStatusRequest.newBuilder()
                    .setOrderId(orderId)
                    .setStatus(status)
                    .build();
            
            StoreServiceOuterClass.UpdateOrderStatusResponse response = 
                storeServiceStub.updateOrderStatus(request);
            
            log.info("Order {} status update result: {}", orderId, response.getSuccess());
            return response.getSuccess();
            
        } catch (Exception e) {
            log.error("Error updating order status via gRPC: {}", e.getMessage(), e);
            return false;
        }
    }
}



