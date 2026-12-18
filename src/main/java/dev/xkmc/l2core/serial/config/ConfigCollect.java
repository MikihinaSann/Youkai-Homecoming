// Vendored from L2 libraries (lcy0x1), ported to Fabric
package dev.xkmc.l2core.serial.config;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Documented
@Retention(RUNTIME)
@Target(FIELD)
public @interface ConfigCollect {

	CollectType value();

}
