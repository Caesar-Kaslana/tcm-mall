package com.tcmmall.controller;

import com.tcmmall.entity.Address;
import com.tcmmall.mapper.AddressMapper;
import com.tcmmall.security.AuthContext;
import com.tcmmall.service.AddressService;
import com.tcmmall.vo.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {
    private final AddressService service;
    private final AddressMapper addresses;
    private final AuthContext auth;

    @GetMapping("/list")
    public Result<List<Address>> list() {
        return Result.success(addresses.selectByUserId(auth.userId()));
    }

    @PostMapping("/add")
    public Result<Address> add(@Valid @RequestBody Address address) {
        return Result.success(service.save(auth.userId(), address, true));
    }

    @PutMapping("/update")
    public Result<Address> update(@Valid @RequestBody Address address) {
        return Result.success(service.save(auth.userId(), address, false));
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(auth.userId(), id);
        return Result.success();
    }

    @GetMapping("/detail/{id}")
    public Result<Address> detail(@PathVariable Long id) {
        return Result.success(service.owned(auth.userId(), id));
    }

    @PutMapping("/default/{id}")
    public Result<Void> setDefault(@PathVariable Long id) {
        service.setDefault(auth.userId(), id);
        return Result.success();
    }
}
