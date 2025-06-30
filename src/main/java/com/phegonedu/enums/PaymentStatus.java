// In com.phegonedu.enums.PaymentStatus
package com.phegonedu.enums;

public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED,
    ABANDONED,
    // Add other statuses if Paystack returns them and you want to track them
    // e.g., DISPUTED, REFUNDED

    ; // Semicolon needed if you have methods below

//    public static PaymentStatus fromPaystackStatus(String paystackStatus) {
//        return switch (paystackStatus.toLowerCase()) {
//            case "success" -> SUCCESS;
//            case "failed" -> FAILED;
//            case "abandoned" -> ABANDONED;
//            case "cancelled" -> CANCELLED; // Paystack might not explicitly send 'cancelled' but it's good to have
//            case "reversed" -> FAILED; // Or create a REVERSED status if distinct handling needed
//            default -> PENDING; // Default to PENDING for unknown or interim statuses
//        };
//    }
}