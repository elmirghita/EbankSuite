import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { appSettings } from '../app.settings';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak = new Keycloak({
    url: appSettings.keycloak.url,
    realm: appSettings.keycloak.realm,
    clientId: appSettings.keycloak.clientId,
  });


  async init(): Promise<void> {
    await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
  }


  async getValidToken(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();   // la session Keycloak a expiré
    }
    return this.keycloak.token;
  }

  get username(): string {
    return this.keycloak.tokenParsed?.['preferred_username'] ?? '';
  }

  get fullName(): string {
    const t = this.keycloak.tokenParsed;
    return t ? `${t['given_name'] ?? ''} ${t['family_name'] ?? ''}`.trim() : '';
  }

  hasRole(role: string): boolean {
    return this.keycloak.hasRealmRole(role);
  }

  isClient(): boolean {
    return this.hasRole('CLIENT');
  }

  isConseiller(): boolean {
    return this.hasRole('CONSEILLER');
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }
}
