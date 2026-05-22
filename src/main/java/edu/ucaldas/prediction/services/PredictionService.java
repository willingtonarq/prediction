package edu.ucaldas.prediction.services;


import edu.ucaldas.prediction.dtos.request.PredictionRequest;
import edu.ucaldas.prediction.dtos.response.PredictionResponse;
import edu.ucaldas.prediction.entities.Prediction;
import edu.ucaldas.prediction.entities.Team;
import edu.ucaldas.prediction.entities.TeamStatistics;
import edu.ucaldas.prediction.mappers.PredictionMapper;
import edu.ucaldas.prediction.repositories.MatchRepository;
import edu.ucaldas.prediction.repositories.PredictionRepository;
import edu.ucaldas.prediction.repositories.TeamStatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final TeamService teamService;
    private final LLMService llmService;
    private final TeamStatisticsRepository statisticsRepository;
    private final PredictionRepository predictionRepository;
    private final PredictionMapper predictionMapper;

    public PredictionResponse predict(
            PredictionRequest request
    ) {

        Team homeTeam =
                teamService.findEntityByName(request.getHomeTeamName());

        Team awayTeam =
                teamService.findEntityByName(request.getAwayTeamName());

        TeamStatistics homeStats =
                statisticsRepository.findByTeam(homeTeam)
                        .orElseThrow();

        TeamStatistics awayStats =
                statisticsRepository.findByTeam(awayTeam)
                        .orElseThrow();

        double homeScore =
                (homeStats.getWinRate() * 0.7)
                        + (homeStats.getAvgGoals() * 0.3);

        double awayScore =
                (awayStats.getWinRate() * 0.7)
                        + (awayStats.getAvgGoals() * 0.3);

        Team winner =
                homeScore >= awayScore
                        ? homeTeam
                        : awayTeam;

        double total = homeScore + awayScore;

        double homeProbability =
                (homeScore / total) * 100;

        double awayProbability =
                (awayScore / total) * 100;

        Prediction prediction = new Prediction();

        prediction.setPredictedWinner(winner);
        prediction.setConfidence(
                Math.max(
                        homeProbability,
                        awayProbability
                )
        );

        prediction.setHomeWinProbability(homeProbability);
        prediction.setAwayWinProbability(awayProbability);
        prediction.setDrawProbability(10.0);

        prediction.setModelVersion("v1-basic-score");

        prediction.setReasoning(llmService.generateExplanation(homeTeam.getName(), awayTeam.getName(), prediction.getPredictedWinner().getName(), prediction.getConfidence()));

        return predictionMapper.toResponse(
                predictionRepository.save(prediction)
        );
    }
}
