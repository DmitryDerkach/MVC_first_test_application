package mapper;

/* Описание (2026): общий контракт маппера: превратить объект F в объект T (например, CreateUserDto -> User). */
public interface Mapper<F, T> {

	T mapFrom(F object);
}
