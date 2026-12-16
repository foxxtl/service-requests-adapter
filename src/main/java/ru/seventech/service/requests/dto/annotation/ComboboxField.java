package ru.seventech.service.requests.dto.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Аннотирует поля DTO класса типа combobox, которые хранят значения в формате {@code List<String>}
 * <br>Без этой аннотации они будут передаваться в FetchFields как детализация
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ComboboxField {


}
