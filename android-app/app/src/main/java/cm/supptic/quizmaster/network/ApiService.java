package cm.supptic.quizmaster.network;

import cm.supptic.quizmaster.model.Models.*;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {
    @POST("auth/register") Call<User> register(@Body RegisterRequest body);
    @POST("auth/login") Call<Token> login(@Body LoginRequest body);
    @GET("auth/me") Call<User> me();
    @GET("courses") Call<CourseList> courses();
    @Multipart @POST("courses/upload")
    Call<Course> upload(@Part MultipartBody.Part file, @Part("title") RequestBody title);
    @POST("quizzes/generate") Call<Quiz> generate(@Body GenerateRequest body);
    @GET("quizzes/{id}") Call<Quiz> quiz(@Path("id") String id);
    @POST("quizzes/{id}/submit") Call<Result> submit(@Path("id") String id, @Body SubmitRequest body);
    @GET("statistics") Call<Statistics> statistics();
}
