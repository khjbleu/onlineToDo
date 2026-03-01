package com.onlinetodo;

import com.onlinetodo.core.common.datastore.UserPreferencesDataStore;
import com.onlinetodo.core.network.api.AuthApi;
import com.onlinetodo.sync.SyncManager;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.Providers;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;

@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class MainActivity_MembersInjector implements MembersInjector<MainActivity> {
  private final Provider<SyncManager> syncManagerProvider;

  private final Provider<AuthApi> authApiProvider;

  private final Provider<UserPreferencesDataStore> userPrefsProvider;

  public MainActivity_MembersInjector(Provider<SyncManager> syncManagerProvider,
      Provider<AuthApi> authApiProvider, Provider<UserPreferencesDataStore> userPrefsProvider) {
    this.syncManagerProvider = syncManagerProvider;
    this.authApiProvider = authApiProvider;
    this.userPrefsProvider = userPrefsProvider;
  }

  public static MembersInjector<MainActivity> create(Provider<SyncManager> syncManagerProvider,
      Provider<AuthApi> authApiProvider, Provider<UserPreferencesDataStore> userPrefsProvider) {
    return new MainActivity_MembersInjector(syncManagerProvider, authApiProvider, userPrefsProvider);
  }

  public static MembersInjector<MainActivity> create(
      javax.inject.Provider<SyncManager> syncManagerProvider,
      javax.inject.Provider<AuthApi> authApiProvider,
      javax.inject.Provider<UserPreferencesDataStore> userPrefsProvider) {
    return new MainActivity_MembersInjector(Providers.asDaggerProvider(syncManagerProvider), Providers.asDaggerProvider(authApiProvider), Providers.asDaggerProvider(userPrefsProvider));
  }

  @Override
  public void injectMembers(MainActivity instance) {
    injectSyncManager(instance, syncManagerProvider.get());
    injectAuthApi(instance, authApiProvider.get());
    injectUserPrefs(instance, userPrefsProvider.get());
  }

  @InjectedFieldSignature("com.onlinetodo.MainActivity.syncManager")
  public static void injectSyncManager(MainActivity instance, SyncManager syncManager) {
    instance.syncManager = syncManager;
  }

  @InjectedFieldSignature("com.onlinetodo.MainActivity.authApi")
  public static void injectAuthApi(MainActivity instance, AuthApi authApi) {
    instance.authApi = authApi;
  }

  @InjectedFieldSignature("com.onlinetodo.MainActivity.userPrefs")
  public static void injectUserPrefs(MainActivity instance, UserPreferencesDataStore userPrefs) {
    instance.userPrefs = userPrefs;
  }
}
