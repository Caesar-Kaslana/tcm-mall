package com.tcmmall.service;

import com.tcmmall.entity.Address;
import com.tcmmall.mapper.AddressMapper;
import com.tcmmall.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

import static com.tcmmall.exception.BusinessException.*;

@Service
@RequiredArgsConstructor
public class AddressService {
    private final AddressMapper addresses;
    private final UserMapper users;

    public Address owned(Long userId, Long id) {
        Address address = found(addresses.selectById(id), "收货地址");
        checkOwner(address.getUserId(), userId);
        return address;
    }

    @Transactional
    public Address save(Long userId, Address body, boolean creating) {
        // Serialize default selection, including the first address when there is no row to lock yet.
        users.lockById(userId);
        if (!creating) {
            require(body.getId() != null, 400, "缺少地址ID");
            owned(userId, body.getId());
        }
        checkRequired(body.getReceiverName(), creating, "收货人");
        checkRequired(body.getReceiverPhone(), creating, "联系电话");
        checkRequired(body.getDetailAddress(), creating, "详细地址");
        body.setUserId(userId);
        if (creating && addresses.selectDefaultByUserId(userId) == null) body.setIsDefault(1);
        if (Integer.valueOf(1).equals(body.getIsDefault())) addresses.clearDefault(userId);
        if (creating) addresses.insert(body);
        else addresses.update(body);
        return addresses.selectById(body.getId());
    }

    private void checkRequired(String value, boolean creating, String name) {
        if (creating || value != null) require(StringUtils.hasText(value), 400, name + "不能为空");
    }

    @Transactional
    public void delete(Long userId, Long id) {
        users.lockById(userId);
        Address target = owned(userId, id);
        addresses.deleteOwned(id, userId);
        if (target.getIsDefault() == 1) {
            List<Address> remaining = addresses.selectByUserId(userId);
            if (!remaining.isEmpty()) addresses.setDefault(remaining.get(0).getId(), userId);
        }
    }

    @Transactional
    public void setDefault(Long userId, Long id) {
        users.lockById(userId);
        owned(userId, id);
        addresses.clearDefault(userId);
        addresses.setDefault(id, userId);
    }
}
