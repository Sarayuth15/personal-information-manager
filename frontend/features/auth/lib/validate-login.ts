/** Client-side checks matching the backend's LoginRequest constraints. */

export const USERNAME_MAX = 50;
export const PASSWORD_MAX = 128;

export interface LoginValues {
  username: string;
  password: string;
}

export type LoginErrors = Partial<Record<keyof LoginValues, string>>;

export function validateLogin(values: LoginValues): LoginErrors {
  const errors: LoginErrors = {};
  const username = values.username.trim();
  if (!username) errors.username = "Enter your username.";
  else if (username.length > USERNAME_MAX) errors.username = `Username must be at most ${USERNAME_MAX} characters.`;

  if (!values.password) errors.password = "Enter your password.";
  else if (values.password.length > PASSWORD_MAX) errors.password = `Password must be at most ${PASSWORD_MAX} characters.`;
  return errors;
}
