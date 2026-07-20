package com.somirk.platform.core.message.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.message.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
}
