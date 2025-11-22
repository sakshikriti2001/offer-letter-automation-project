package com.oit.skillportal.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PaginatedResponse<T> {
    private List<T> result;
    private long total;
    private int page;
    private int pageSize;
}