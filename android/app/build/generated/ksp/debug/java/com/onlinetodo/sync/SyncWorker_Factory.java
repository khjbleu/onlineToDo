package com.onlinetodo.sync;

import android.content.Context;
import androidx.work.WorkerParameters;
import com.onlinetodo.core.data.repository.TeamRepository;
import com.onlinetodo.core.data.repository.TodoRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Provider;
import dagger.internal.Providers;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class SyncWorker_Factory {
  private final Provider<TodoRepository> todoRepositoryProvider;

  private final Provider<TeamRepository> teamRepositoryProvider;

  public SyncWorker_Factory(Provider<TodoRepository> todoRepositoryProvider,
      Provider<TeamRepository> teamRepositoryProvider) {
    this.todoRepositoryProvider = todoRepositoryProvider;
    this.teamRepositoryProvider = teamRepositoryProvider;
  }

  public SyncWorker get(Context context, WorkerParameters workerParams) {
    return newInstance(context, workerParams, todoRepositoryProvider.get(), teamRepositoryProvider.get());
  }

  public static SyncWorker_Factory create(
      javax.inject.Provider<TodoRepository> todoRepositoryProvider,
      javax.inject.Provider<TeamRepository> teamRepositoryProvider) {
    return new SyncWorker_Factory(Providers.asDaggerProvider(todoRepositoryProvider), Providers.asDaggerProvider(teamRepositoryProvider));
  }

  public static SyncWorker_Factory create(Provider<TodoRepository> todoRepositoryProvider,
      Provider<TeamRepository> teamRepositoryProvider) {
    return new SyncWorker_Factory(todoRepositoryProvider, teamRepositoryProvider);
  }

  public static SyncWorker newInstance(Context context, WorkerParameters workerParams,
      TodoRepository todoRepository, TeamRepository teamRepository) {
    return new SyncWorker(context, workerParams, todoRepository, teamRepository);
  }
}
