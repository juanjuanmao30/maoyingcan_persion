import preferences from '@ohos.data.preferences';
import { Env } from '../config/env';

const SETTINGS_NAME = 'app_settings';

export interface Settings {
  baseUrl: string;
  token?: string;
}

async function getPreferences(): Promise<preferences.Preferences> {
  return preferences.getPreferences(globalThis.abilityContext, SETTINGS_NAME);
}

export async function loadSettings(): Promise<Settings> {
  const pref = await getPreferences();
  const baseUrl = await pref.get('baseUrl', Env.defaultBaseUrl) as string;
  const token = await pref.get('token', '') as string;
  return { baseUrl, token: token || undefined };
}

export async function saveBaseUrl(baseUrl: string): Promise<void> {
  const pref = await getPreferences();
  await pref.put('baseUrl', baseUrl);
  await pref.flush();
}

export async function saveToken(token?: string): Promise<void> {
  const pref = await getPreferences();
  if (token) {
    await pref.put('token', token);
  } else {
    await pref.delete('token');
  }
  await pref.flush();
}
