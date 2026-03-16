package see.hashtag;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import see.hashtag.controller.MainController;
import see.hashtag.model.ApiClient;
import see.hashtag.service.ApiService;

public class App extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        ApiService apiService = new ApiService(new ApiClient());

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/see/hashtag/view/main.fxml"));
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setApiService(apiService);

        stage.setTitle("NetSentinel API Client");
        stage.setScene(new Scene(root, 960, 640));
        stage.show();
    }
}
