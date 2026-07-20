package com.somirk.platform.core.message.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.message.entity.ChatGroupMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatGroupMemberMapper extends BaseMapper<ChatGroupMember> {
}
