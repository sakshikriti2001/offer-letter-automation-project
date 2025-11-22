package com.oit.skillportal.utility;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OfferMessageResult<T> {
    private Object error;
    private String message;
    private T data;

    public static OfferMessageResult dataFound(Object data){
        return new OfferMessageResult(null, "Successful", data);
    }

    public static OfferMessageResult error(Object error){
        return new OfferMessageResult(error, "error", null);
    }

    public static OfferMessageResult error(Object error, String msg){
        return new OfferMessageResult(error, msg, null);
    }

    public static OfferMessageResult noContent(){
        return new OfferMessageResult(null,"No content found",null);
    }

}
