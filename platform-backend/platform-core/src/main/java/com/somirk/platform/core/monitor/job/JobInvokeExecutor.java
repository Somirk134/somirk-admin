package com.somirk.platform.core.monitor.job;

import com.somirk.platform.shared.api.ApiExceptions;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析并执行 invokeTarget，格式：beanName.methodName() 或 beanName.methodName('arg1','arg2')
 */
@Component
public class JobInvokeExecutor {
    private static final Pattern TARGET = Pattern.compile(
            "^([a-zA-Z0-9_]+)\\.([a-zA-Z0-9_]+)\\((.*)\\)$");

    private final ApplicationContext applicationContext;

    public JobInvokeExecutor(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public Object invoke(String invokeTarget) throws Exception {
        if (invokeTarget == null || invokeTarget.isBlank()) {
            throw ApiExceptions.conflict("调用目标不能为空");
        }
        Matcher matcher = TARGET.matcher(invokeTarget.trim());
        if (!matcher.matches()) {
            throw ApiExceptions.badRequest("调用目标格式错误，示例：cleanupTask.run()");
        }
        String beanName = matcher.group(1);
        String methodName = matcher.group(2);
        List<String> args = parseArgs(matcher.group(3));
        Object bean = applicationContext.getBean(beanName);
        Method method = resolveMethod(bean.getClass(), methodName, args.size());
        if (args.isEmpty()) {
            return method.invoke(bean);
        }
        Object[] converted = new Object[args.size()];
        Class<?>[] types = method.getParameterTypes();
        for (int i = 0; i < args.size(); i++) {
            converted[i] = convert(args.get(i), types[i]);
        }
        return method.invoke(bean, converted);
    }

    private static Method resolveMethod(Class<?> type, String methodName, int argCount) throws NoSuchMethodException {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == argCount) {
                return method;
            }
        }
        throw new NoSuchMethodException(type.getSimpleName() + "." + methodName + "(" + argCount + ")");
    }

    private static List<String> parseArgs(String raw) {
        List<String> args = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return args;
        }
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        char quote = 0;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if ((c == '\'' || c == '"') && !inQuote) {
                inQuote = true;
                quote = c;
                continue;
            }
            if (inQuote && c == quote) {
                inQuote = false;
                continue;
            }
            if (!inQuote && c == ',') {
                args.add(current.toString().trim());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        if (!current.isEmpty() || !args.isEmpty()) {
            args.add(current.toString().trim());
        }
        return args.stream().filter(s -> !s.isEmpty()).toList();
    }

    private static Object convert(String value, Class<?> target) {
        if (target == String.class) {
            return value;
        }
        if (target == int.class || target == Integer.class) {
            return Integer.parseInt(value);
        }
        if (target == long.class || target == Long.class) {
            return Long.parseLong(value);
        }
        if (target == boolean.class || target == Boolean.class) {
            return Boolean.parseBoolean(value);
        }
        throw ApiExceptions.badRequest("不支持的参数类型：" + target.getSimpleName());
    }
}
