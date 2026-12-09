import kotlin.reflect.KClass

class Box<T>

@Qualifier
annotation class Foo(val type: KClass<*>)

@Foo(<!CLASS_LITERAL_LHS_NOT_A_CLASS!>Box<T>::class<!>)
fun <T> foo() = Unit
