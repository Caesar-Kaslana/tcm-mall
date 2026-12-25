package com.tcmmall.mapper;

import com.tcmmall.entity.User;
import com.tcmmall.dto.AccountRequests.Profile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserMapper {
    int insert(User user);
    int update(@Param("id") Long id, @Param("profile") Profile profile);
    int updatePassword(@Param("id") Long id, @Param("password") String password);
    int updateStatus(@Param("id") Long id, @Param("status") int status);
    int revokeTokens(Long id);
    User selectById(Long id);
    User selectForUpdate(Long id);
    Long lockById(Long id);
    User selectByUsername(String username);
    List<User> selectList(@Param("keyword") String keyword);
    long count();
}
