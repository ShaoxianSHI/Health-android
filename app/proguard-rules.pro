# Release 构建的 R8 keep 规则。

# 保留注解与泛型签名，org.json / 协程元数据依赖它们。
-keepattributes *Annotation*, InnerClasses, Signature

# Garmin 数据层只使用 org.json 与 java.net，不依赖反射。
# 后续接入 Room 时，在这里为实体和 DAO 添加 keep 规则。
