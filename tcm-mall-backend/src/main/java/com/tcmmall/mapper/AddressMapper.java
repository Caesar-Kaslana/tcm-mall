package com.tcmmall.mapper;

import com.tcmmall.entity.Address;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface AddressMapper {
    int insert(Address address);
    int update(Address address);
    int deleteOwned(@Param("id") Long id, @Param("userId") Long userId);
    int clearDefault(Long userId);
    int setDefault(@Param("id") Long id, @Param("userId") Long userId);
    Address selectById(Long id);
    List<Address> selectByUserId(Long userId);
    Address selectDefaultByUserId(Long userId);
}
