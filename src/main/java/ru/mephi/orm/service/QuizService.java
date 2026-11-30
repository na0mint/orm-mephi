package ru.mephi.orm.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.orm.domain.Question;
import ru.mephi.orm.domain.Quiz;
import ru.mephi.orm.dto.Quizzes;
import ru.mephi.orm.repository.QuestionRepository;
import ru.mephi.orm.repository.QuizRepository;
import ru.mephi.orm.repository.QuizSubmissionRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class QuizService {
    private final QuizRepository quizzes;
    private final QuestionRepository questions;
    private final QuizSubmissionRepository results;
    private final ContentService content;
    private final Access access;

    public Quizzes.QuizView get(long id) {
        return view(find(id));
    }

    public Quizzes.QuizView forModule(long moduleId) {
        content.findModule(moduleId);
        return view(quizzes.findByModuleId(moduleId).orElseThrow(() -> ApiException.missing("Quiz for module", moduleId)));
    }

    @Transactional
    public Quizzes.QuizView create(long moduleId, Quizzes.QuizInput input) {
        var module = content.findModule(moduleId);
        access.manage(module.getCourse());
        if (quizzes.findByModuleId(moduleId).isPresent()) {
            throw ApiException.conflict("The module already has a quiz");
        }
        return view(quizzes.save(new Quiz(module, input.title().strip(), input.timeLimit())));
    }

    @Transactional
    public Quizzes.QuizView update(long id, Quizzes.QuizInput input) {
        var quiz = editable(id);
        quiz.setTitle(input.title().strip());
        quiz.setTimeLimit(input.timeLimit());
        return view(quiz);
    }

    @Transactional
    public void delete(long id) {
        var quiz = lock(id);
        access.manage(quiz.getModule().getCourse());
        quizzes.delete(quiz);
    }

    @Transactional
    public Quizzes.QuestionView addQuestion(long quizId, Quizzes.QuestionInput input) {
        var quiz = editable(quizId);
        if (quiz.getQuestions().size() >= 100) {
            throw ApiException.conflict("A quiz can have up to 100 questions");
        }
        var question = new Question(quiz, input.text().strip(), input.type());
        apply(question, input);
        return Quizzes.QuestionView.of(questions.save(question), true);
    }

    @Transactional
    public Quizzes.QuestionView updateQuestion(long id, Quizzes.QuestionInput input) {
        var question = findQuestion(id);
        editable(question.getQuiz().getId());
        apply(question, input);
        questions.flush();
        return Quizzes.QuestionView.of(question, true);
    }

    @Transactional
    public void deleteQuestion(long id) {
        var question = findQuestion(id);
        editable(question.getQuiz().getId());
        questions.delete(question);
    }

    Quiz find(long id) {
        return quizzes.findById(id).orElseThrow(() -> ApiException.missing("Quiz", id));
    }

    Quiz lock(long id) {
        return quizzes.lockById(id).orElseThrow(() -> ApiException.missing("Quiz", id));
    }

    List<Question> questions(long quizId) {
        return questions.findByQuizIdOrderByIdAsc(quizId);
    }

    private Quiz editable(long id) {
        var quiz = lock(id);
        access.manage(quiz.getModule().getCourse());
        if (results.existsByQuizId(id)) {
            throw ApiException.conflict("The quiz is locked for editing after its first attempt");
        }
        return quiz;
    }

    private Question findQuestion(long id) {
        return questions.findById(id).orElseThrow(() -> ApiException.missing("Question", id));
    }

    private Quizzes.QuizView view(Quiz quiz) {
        var course = quiz.getModule().getCourse();
        boolean showKey = access.canManage(course);
        if (!showKey) {
            access.enrolled(course.getId(), access.actor().id());
        }
        var questionViews = questions(quiz.getId()).stream()
                .map(question -> Quizzes.QuestionView.of(question, showKey)).toList();
        return Quizzes.QuizView.of(quiz, questionViews);
    }

    private void apply(Question question, Quizzes.QuestionInput input) {
        QuizGrader.validateQuestion(input);
        question.setText(input.text().strip());
        question.setType(input.type());
        question.getOptions().clear();
        input.options().forEach(option -> question.addOption(option.text().strip(), option.correct()));
    }
}
