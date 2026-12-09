package dev.arakiel.curiosfabric.compat.modules.asm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.arakiel.curiosfabric.compat.modules.neoforgecurios.asm.NeoforgeCuriosAsm;
import dev.arakiel.curiosfabric.compat.modules.trinkets.asm.TrinketsAsm;
import java.util.ArrayList;
import java.util.function.IntUnaryOperator;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class CuriosAsmAdapterTest {

  @Test
  void trinketsInvokerCallsTheResolvedMethodDirectly() throws Throwable {
    StringBuilder value = new StringBuilder();
    Object[] args = {"hello"};

    TrinketsAsm.Invoker invoker =
        TrinketsAsm.invoker(StringBuilder.class, "append", args);
    Object result = invoker.invoke(value, args);

    assertEquals("hello", value.toString());
    assertEquals(value, result);
  }

  @Test
  void neoforgeInvokerBoxesPrimitiveReturnValues() throws Throwable {
    Object[] args = {"42"};
    Object result = NeoforgeCuriosAsm
        .staticInvoker(Integer.class, "parseInt", args)
        .invoke(null, args);

    assertEquals(42, result);
  }

  @Test
  void neoforgeConstructorInvokerCreatesTheTargetWithoutReflectionAtCallTime()
      throws Throwable {
    Object value = NeoforgeCuriosAsm
        .constructor(ArrayList.class, new Class<?>[0])
        .create(new Object[0]);

    assertNotNull(value);
    assertEquals(ArrayList.class, value.getClass());
  }

  @Test
  void generatedInterfaceProxyDispatchesWithoutJdkProxyHandlers() {
    Object proxy = TrinketsAsm.proxy(
        new String[]{IntUnaryOperator.class.getName()},
        (name, returnType, parameters, args) -> switch (name) {
          case "applyAsInt" -> ((Integer) args[0]) + 1;
          default -> 0;
        });

    assertNotNull(proxy);
    assertEquals(4, ((IntUnaryOperator) proxy).applyAsInt(3));
  }

  @Test
  void generatedVoidProxyUsesTheSameAsmDispatcher() {
    AtomicBoolean called = new AtomicBoolean();
    Runnable proxy = (Runnable) TrinketsAsm.proxy(
        new String[]{Runnable.class.getName()},
        (name, returnType, parameters, args) -> {
          if (name.equals("run")) {
            called.set(true);
          }
          return null;
        });

    proxy.run();
    assertTrue(called.get());
  }

  @Test
  void neoforgeProxyUsesTheSameGeneratedDispatcherShape() {
    AtomicBoolean called = new AtomicBoolean();
    Runnable proxy = (Runnable) NeoforgeCuriosAsm.proxy(
        new String[]{Runnable.class.getName()},
        (name, returnType, parameters, args) -> {
          if (name.equals("run")) {
            called.set(true);
          }
          return null;
        });

    proxy.run();
    assertTrue(called.get());
  }
}
