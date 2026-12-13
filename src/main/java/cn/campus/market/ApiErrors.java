package cn.campus.market;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static cn.campus.market.MarketController.Result;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Result> expected(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(new Result(null,e.getReason()));
    }
    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Result duplicate() { return new Result(null,"账号已经注册或记录已存在"); }

    @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Result invalid() { return new Result(null,"请检查必填项、字数、价格和图片大小"); }
}
